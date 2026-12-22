package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket

data class ServerPingResult(
    val online: Boolean,
    val latencyMs: Int? = null,
    val versionName: String? = null,
    val playersText: String? = null,
    val motd: String? = null,
    val error: String? = null
)

/**
 * Real Minecraft Server List Ping (SLP) over TCP (protocol v47+/767 compatible status query).
 * Never reports a server as online unless a valid JSON status response is received.
 */
object MinecraftServerPing {
    suspend fun ping(host: String, port: Int, timeoutMs: Int = 4500): ServerPingResult =
        withContext(Dispatchers.IO) {
            val cleanHost = host.trim()
            if (cleanHost.isEmpty() || port !in 1..65535) {
                return@withContext ServerPingResult(false, error = "Invalid host or port")
            }
            var socket: Socket? = null
            try {
                socket = Socket()
                val startNs = System.nanoTime()
                socket.connect(InetSocketAddress(cleanHost, port), timeoutMs)
                socket.soTimeout = timeoutMs
                val latency = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)

                val out = DataOutputStream(socket.getOutputStream())
                val input = DataInputStream(socket.getInputStream())

                // Handshake packet (0x00)
                val handshake = ByteArrayOutputStream()
                val hsOut = DataOutputStream(handshake)
                writeVarInt(hsOut, 0x00)
                writeVarInt(hsOut, 767) // 1.21 protocol
                val hostBytes = cleanHost.toByteArray(Charsets.UTF_8)
                writeVarInt(hsOut, hostBytes.size)
                hsOut.write(hostBytes)
                hsOut.writeShort(port)
                writeVarInt(hsOut, 1) // next state: status
                val hsBytes = handshake.toByteArray()
                writeVarInt(out, hsBytes.size)
                out.write(hsBytes)

                // Status Request packet (0x00)
                writeVarInt(out, 0x01)
                writeVarInt(out, 0x00)
                out.flush()

                // Read response
                readVarInt(input) // packet length
                val packetId = readVarInt(input)
                if (packetId != 0x00) {
                    return@withContext ServerPingResult(false, latencyMs = latency, error = "Unexpected packet $packetId")
                }
                val jsonLen = readVarInt(input)
                if (jsonLen !in 1..2_000_000) {
                    return@withContext ServerPingResult(false, latencyMs = latency, error = "Invalid response length")
                }
                val jsonBytes = ByteArray(jsonLen)
                input.readFully(jsonBytes)
                val json = JSONObject(String(jsonBytes, Charsets.UTF_8))

                val version = json.optJSONObject("version")?.optString("name")
                val playersObj = json.optJSONObject("players")
                val playersText = if (playersObj != null) {
                    "${playersObj.optInt("online")}/${playersObj.optInt("max")}"
                } else null
                val rawDesc = json.opt("description")
                val motd = when (rawDesc) {
                    is String -> stripFormatting(rawDesc)
                    is JSONObject -> stripFormatting(extractJsonText(rawDesc))
                    else -> null
                }?.take(120)

                ServerPingResult(
                    online = true,
                    latencyMs = latency,
                    versionName = version,
                    playersText = playersText,
                    motd = motd
                )
            } catch (ex: Exception) {
                ServerPingResult(false, error = ex.localizedMessage ?: "Unreachable")
            } finally {
                runCatching { socket?.close() }
            }
        }

    private fun extractJsonText(obj: JSONObject): String {
        val sb = StringBuilder(obj.optString("text", ""))
        val extra = obj.optJSONArray("extra")
        if (extra != null) {
            for (i in 0 until extra.length()) {
                val item = extra.opt(i)
                when (item) {
                    is String -> sb.append(item)
                    is JSONObject -> sb.append(extractJsonText(item))
                }
            }
        }
        return sb.toString()
    }

    private fun stripFormatting(text: String): String =
        text.replace(Regex("§[0-9a-fk-orA-FK-OR]"), "").replace(Regex("\\s+"), " ").trim()

    private fun writeVarInt(out: DataOutputStream, value: Int) {
        var v = value
        while (true) {
            if ((v and 0xFFFFFF80.toInt()) == 0) {
                out.writeByte(v)
                return
            }
            out.writeByte((v and 0x7F) or 0x80)
            v = v ushr 7
        }
    }

    private fun readVarInt(input: DataInputStream): Int {
        var numRead = 0
        var result = 0
        var read: Int
        do {
            read = input.readByte().toInt()
            val value = read and 0x7F
            result = result or (value shl (7 * numRead))
            numRead++
            if (numRead > 5) throw RuntimeException("VarInt too big")
        } while ((read and 0x80) != 0)
        return result
    }
}
