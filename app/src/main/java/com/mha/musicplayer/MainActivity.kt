package com.mha.musicplayer

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.setPadding
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

data class Track(val title: String, val artist: String, val uri: Uri)

class MainActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private lateinit var playButton: Button
    private val tracks = mutableListOf<Track>()
    private var selectedTitle = "Henüz şarkı seçilmedi"

    private val radios = listOf(
        Triple("SomaFM – Groove Salad", "Elektronik / chill", "https://ice1.somafm.com/groovesalad-128-mp3"),
        Triple("SomaFM – Drone Zone", "Ambient", "https://ice1.somafm.com/dronezone-128-mp3")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 9, 15)
        MobileAds.initialize(this) {}
        player = ExoPlayer.Builder(this).build()
        buildScreen()
        requestAudioPermission()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20)
            setBackgroundColor(android.graphics.Color.rgb(9, 9, 15))
        }
        val header = TextView(this).apply {
            text = "MHA MUSIC PLAYER"
            textSize = 23f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(8)
        }
        status = TextView(this).apply {
            text = selectedTitle
            textSize = 15f
            setTextColor(0xFFB8A7E8.toInt())
            gravity = Gravity.CENTER
            setPadding(8)
        }
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        val prev = makeButton("⏮") { player?.seekToPrevious() }
        playButton = makeButton("▶") { togglePlayback() }
        val next = makeButton("⏭") { player?.seekToNext() }
        controls.addView(prev); controls.addView(playButton); controls.addView(next)

        val tabs = LinearLayout(this).apply { gravity = Gravity.CENTER }
        tabs.addView(makeButton("TELEFONUM") { showLocalTracks() })
        tabs.addView(makeButton("RADYO") { showRadios() })

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(header)
        root.addView(status)
        root.addView(controls)
        root.addView(tabs)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val ad = AdView(this).apply {
            adUnitId = "ca-app-pub-2939527208131332/2405875595"
            setAdSize(AdSize.BANNER)
            loadAd(AdRequest.Builder().build())
        }
        root.addView(ad, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
        player?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playButton.text = if (isPlaying) "Ⅱ" else "▶"
            }
        })
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 12f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF6D28D9.toInt()))
            setOnClickListener { action() }
        }

    private fun requestAudioPermission() {
        val permission = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            showLocalTracks()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(permission), 101)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) showLocalTracks()
        else status.text = "Müzikleri listelemek için ses izni gerekiyor."
    }

    private fun showLocalTracks() {
        list.removeAllViews()
        tracks.clear()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val cursor: Cursor? = contentResolver.query(collection, projection, selection, null, "${MediaStore.Audio.Media.TITLE} ASC")
        cursor?.use {
            val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            while (it.moveToNext()) {
                val id = it.getLong(idCol)
                val uri = ContentUris.withAppendedId(collection, id)
                tracks.add(Track(it.getString(titleCol) ?: "Bilinmeyen", it.getString(artistCol) ?: "Bilinmeyen", uri))
            }
        }
        if (tracks.isEmpty()) addMessage("Telefonda müzik bulunamadı.")
        tracks.forEachIndexed { index, track ->
            addTrackRow("${track.title}  •  ${track.artist}") {
                selectedTitle = track.title
                status.text = selectedTitle
                player?.setMediaItems(tracks.map { MediaItem.fromUri(it.uri) }, index, 0L)
                player?.prepare()
                player?.play()
            }
        }
    }

    private fun showRadios() {
        list.removeAllViews()
        addMessage("İnternet radyosu dinlemek için bir istasyon seç.")
        radios.forEach { radio ->
            addTrackRow("${radio.first}  •  ${radio.second}") {
                selectedTitle = radio.first
                status.text = "Canlı yayın: ${radio.first}"
                player?.setMediaItem(MediaItem.fromUri(radio.third))
                player?.prepare()
                player?.play()
            }
        }
    }

    private fun addTrackRow(label: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF171725.toInt()))
            setOnClickListener { action() }
        }
        list.addView(button, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addMessage(message: String) {
        list.addView(TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(0xFFB8B8C8.toInt())
            setPadding(12)
        })
    }

    private fun togglePlayback() {
        val p = player ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    override fun onStop() {
        super.onStop()
        // Playback remains available while the activity is visible; a media playback service
        // will be added in the next iteration for reliable background/lock-screen controls.
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
