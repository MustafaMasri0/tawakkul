package com.tawakkul.core.audio

import android.content.Context
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.decoder.DecoderInputBuffer
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.BaseRenderer
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RendererCapabilities
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.RandomAccessFile
import java.nio.channels.FileChannel
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

class Catcher : BaseRenderer(C.TRACK_TYPE_AUDIO) {
    @Volatile var from = 0L
    val got = java.util.Collections.synchronizedList(mutableListOf<Pair<Long, ByteArray>>())
    private val buf = DecoderInputBuffer(DecoderInputBuffer.BUFFER_REPLACEMENT_MODE_NORMAL)
    override fun getName() = "c"
    override fun supportsFormat(format: Format) =
        RendererCapabilities.create(if (MimeTypes.isAudio(format.sampleMimeType)) C.FORMAT_HANDLED else C.FORMAT_UNSUPPORTED_TYPE)
    override fun onPositionReset(positionUs: Long, joining: Boolean, sampleStreamIsResetToKeyFrame: Boolean) { from = positionUs; got.clear() }
    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        while (got.size < 24) {
            buf.clear()
            val r = readSource(formatHolder, buf, 0)
            if (r == C.RESULT_NOTHING_READ) return
            if (r == C.RESULT_FORMAT_READ) continue
            if (buf.isEndOfStream) return
            buf.flip()
            if (buf.timeUs < from) continue
            val b = ByteArray(buf.data!!.remaining()); buf.data!!.get(b)
            got += buf.timeUs to b
        }
    }
    override fun isReady() = got.size >= 24
    override fun isEnded() = hasReadStreamToEnd()
}

@RunWith(RobolectricTestRunner::class)
class SeekProto {
    @Test fun seek() {
        val dir = File(System.getenv("AUDIO")!!)
        val flags = System.getenv("FLAGS")!!.toInt()
        val step = System.getenv("STEP")!!.toInt()
        val stream = System.getenv("STREAM") == "1"
        System.getenv("NAMES")!!.split(",").forEach { n ->
            val lines = File(dir, "$n.txt").readLines()
            val starts = lines.drop(1).map(String::toLong)
            val f = File(dir, "$n.mp3")
            val idx = Frames(f)
            val c = Catcher()
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            val src = ProgressiveMediaSource.Factory(DefaultDataSource.Factory(ctx), androidx.media3.extractor.ExtractorsFactory { arrayOf(if (flags == 9) Tabled(idx.table()) else Mp3Extractor(flags)) })
            val p = ExoPlayer.Builder(ctx, RenderersFactory { _, _, _, _, _ -> arrayOf(c) }, src).build()
            p.setMediaItem(MediaItem.fromUri(if (stream) lines[0] else f.toURI().toString()))
            p.prepare()
            val t0 = System.currentTimeMillis()
            val errs = (starts.indices step step).map { i ->
                p.seekTo(starts[i])
                val target = starts[i]
                val end = System.currentTimeMillis() + 20000
                while (!(c.from / 1000 == target + 1_000_000_000L && c.got.size >= 24 && p.playbackState == Player.STATE_READY)) {
                    shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(10)); Thread.sleep(1)
                    p.playerError?.let { throw it }
                    if (System.currentTimeMillis() > end) error("$n verse ${i + 1} stuck ${c.from} ${c.got.size} ${p.playbackState}")
                }
                val real = idx.locate(c.got.map { it.second }, target / 1000.0)
                (real - target / 1000.0)
            }
            val worst = errs.indices.maxBy { kotlin.math.abs(errs[it]) }
            println("RESULT $n stream=$stream flags=$flags checks=${errs.size} worst=%.3f at verse ${worst * step + 1} over0.1=${errs.count { kotlin.math.abs(it) > 0.1 }} min=%.3f max=%.3f ms=${System.currentTimeMillis() - t0}".format(errs[worst], errs.min(), errs.max()))
            p.release()
        }
    }
}

class Frames(f: File) {
    private val b = RandomAccessFile(f, "r").channel.let { it.map(FileChannel.MapMode.READ_ONLY, 0, it.size()) }
    private val pos = IntArray(700000); private val times = DoubleArray(700001); private var count = 0
    private val sizes = IntArray(700000)
    init {
        var p = if (b[0].toInt() == 'I'.code) 10 + ((b[6].toInt() shl 21) or (b[7].toInt() shl 14) or (b[8].toInt() shl 7) or b[9].toInt()) else 0
        val h = androidx.media3.extractor.MpegAudioUtil.Header()
        var t = 0.0
        while (p + 4 < b.limit()) {
            if (!h.setForHeaderData(b.getInt(p))) { p++; continue }
            pos[count] = p; times[count] = t; sizes[count] = h.frameSize; count++
            if (count > 1 || !xing(p)) t += h.samplesPerFrame.toDouble() / h.sampleRate
            p += h.frameSize
        }
    }
    private fun xing(p: Int) = (p until p + 60).any { val i = b.getInt(it); i == 0x58696e67 || i == 0x496e666f }
    fun table() = (0 until count step 76).let { i -> LongArray(i.count()) { (times[it * 76] * 1e6).toLong() } to LongArray(i.count()) { pos[it * 76].toLong() } }
    fun locate(s: List<ByteArray>, near: Double): Double {
        val hits = (0 until count - s.size).filter { i -> s.indices.all { k -> eq(i + k, s[k]) } }
        check(hits.isNotEmpty()) { "not found" }
        return times[hits.minBy { kotlin.math.abs(times[it] - near) }]
    }
    private fun eq(i: Int, x: ByteArray): Boolean {
        if (sizes[i] != x.size) return false
        for (k in x.indices) if (b[pos[i] + k] != x[k]) return false
        return true
    }
}

class Tabled(private val t: Pair<LongArray, LongArray>) : androidx.media3.extractor.Extractor {
    private val inner = Mp3Extractor(Mp3Extractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
    private var wanted = C.TIME_UNSET
    private var shift = 0L
    override fun sniff(i: androidx.media3.extractor.ExtractorInput) = inner.sniff(i)
    override fun init(o: androidx.media3.extractor.ExtractorOutput) = inner.init(object : androidx.media3.extractor.ExtractorOutput by o {
        override fun track(id: Int, type: Int): androidx.media3.extractor.TrackOutput {
            val track = o.track(id, type)
            return object : androidx.media3.extractor.TrackOutput by track {
                override fun sampleMetadata(timeUs: Long, flags: Int, size: Int, offset: Int, crypto: androidx.media3.extractor.TrackOutput.CryptoData?) {
                    if (wanted != C.TIME_UNSET) { shift = wanted - timeUs; wanted = C.TIME_UNSET }
                    track.sampleMetadata(timeUs + shift, flags, size, offset, crypto)
                }
            }
        }
        override fun seekMap(m: androidx.media3.extractor.SeekMap) = o.seekMap(object : androidx.media3.extractor.SeekMap {
            override fun isSeekable() = true
            override fun getDurationUs() = m.durationUs
            override fun getSeekPoints(timeUs: Long): androidx.media3.extractor.SeekMap.SeekPoints {
                val i = t.first.binarySearch(timeUs).let { if (it >= 0) it else (-it - 2).coerceAtLeast(0) }
                return androidx.media3.extractor.SeekMap.SeekPoints(androidx.media3.extractor.SeekPoint(t.first[i], t.second[i]))
            }
        })
    })
    override fun read(i: androidx.media3.extractor.ExtractorInput, p: androidx.media3.extractor.PositionHolder) = inner.read(i, p)
    override fun seek(position: Long, timeUs: Long) {
        val i = t.second.binarySearch(position)
        wanted = if (i > 0) t.first[i] else C.TIME_UNSET
        shift = 0
        inner.seek(position, timeUs)
    }
    override fun release() = inner.release()
}
