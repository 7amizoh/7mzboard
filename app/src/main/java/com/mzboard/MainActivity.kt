@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.mzboard

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.util.Locale

class MainActivity : ComponentActivity() {
    // Arabic locale so the whole app, dialogs included, is right-to-left
    override fun attachBaseContext(base: Context) {
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale("ar"))
        super.attachBaseContext(base.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var accent by remember { mutableStateOf(Store.prefs(this).getString("accent", "#31244A")!!) }
            AppTheme(accent) {
                Board(this, accent) {
                    accent = it
                    Store.prefs(this).edit().putString("accent", it).apply()
                }
            }
        }
    }
}

private fun duration(path: String): Long {
    val r = MediaMetadataRetriever()
    return try {
        r.setDataSource(path)
        r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
    } catch (_: Exception) {
        0L
    } finally {
        r.release()
    }
}

@Composable
fun Board(activity: ComponentActivity, accent: String, onAccent: (String) -> Unit) {
    val context = LocalContext.current
    var sounds by remember { mutableStateOf(Store.load(context)) }
    var columns by remember { mutableStateOf(Store.prefs(context).getInt("columns", 3)) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("الكل") }
    var playing by remember { mutableStateOf<String?>(null) }
    var settings by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Sound?>(null) }
    var audio by remember { mutableStateOf<String?>(null) }
    var image by remember { mutableStateOf<String?>(null) }
    var length by remember { mutableStateOf(0L) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordPath by remember { mutableStateOf("") }
    val player = remember { Player { playing = it } }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun open(sound: Sound?, path: String) {
        val d = duration(path)
        if (d <= 0) {
            if (sound == null) Store.delete(path)
            toast("ملف صوتي غير صالح")
            if (sound == null) return
        }
        editing = sound
        image = sound?.image
        length = d
        audio = path
    }

    fun close() {
        editing = null
        audio = null
        image = null
    }

    fun update(list: List<Sound>) {
        sounds = list
        Store.save(context, list)
    }

    fun stopRecording() {
        val r = recorder ?: return
        recorder = null
        try {
            r.stop()
            open(null, recordPath)
        } catch (_: Exception) {
            Store.delete(recordPath)
            toast("التسجيل قصير جداً")
        } finally {
            r.release()
        }
    }

    fun startRecording() {
        player.stop()
        val r = MediaRecorder()
        val file = Store.newFile(context, "m4a")
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recordPath = file.absolutePath
            recorder = r
        } catch (_: Exception) {
            r.release()
            file.delete()
            toast("تعذر بدء التسجيل")
        }
    }

    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val path = Store.copy(context, uri)
            if (path != null) open(null, path) else toast("تعذر نسخ الملف")
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val path = Store.copy(context, uri)
            if (path != null) {
                if (image != editing?.image) Store.delete(image)
                image = path
            } else toast("تعذر نسخ الصورة")
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) startRecording() else toast("التسجيل يحتاج صلاحية الميكروفون")
    }

    DisposableEffect(Unit) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                player.stop()
                stopRecording()
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            player.stop()
            recorder?.release()
        }
    }

    val categories = sounds.map { it.category }.distinct()
    val shown = sounds.filter {
        it.name.contains(search, true) && when (filter) {
            "الكل" -> true
            "المفضلة" -> it.favorite
            else -> it.category == filter
        }
    }
    val bar = parseColor(accent)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("7mzboard") },
                actions = {
                    TextButton(onClick = { settings = true }) { Text("الإعدادات", color = on(bar)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bar, titleContentColor = on(bar))
            )
        },
        floatingActionButton = {
            if (recorder == null) FloatingActionButton(onClick = { adding = true }) { Text("+", fontSize = 28.sp) }
            else ExtendedFloatingActionButton(onClick = { stopRecording() }) { Text("■ إيقاف التسجيل") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp)) {
            OutlinedTextField(
                search, { search = it }, Modifier.fillMaxWidth(),
                label = { Text("ابحث عن صوت") }, singleLine = true
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("الكل", "المفضلة") + categories).forEach {
                    FilterChip(selected = filter == it, onClick = { filter = it }, label = { Text(it) })
                }
            }
            if (shown.isEmpty()) Text(
                if (sounds.isEmpty()) "أضف صوتك الأول بزر +" else "لا توجد نتائج",
                Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 90.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(shown, key = { it.id }) { s ->
                    SoundButton(
                        s, playing == s.id,
                        onClick = {
                            if (recorder != null) toast("أوقف التسجيل أولاً")
                            else if (playing == s.id) player.stop() else player.play(s)
                        },
                        onLong = {
                            if (recorder == null) {
                                player.stop()
                                open(s, s.audio)
                            }
                        }
                    )
                }
            }
        }
    }

    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("إضافة صوت") },
        text = {
            Column {
                TextButton(onClick = { adding = false; pickAudio.launch(arrayOf("audio/*")) }) {
                    Text("اختيار ملف صوتي")
                }
                TextButton(onClick = {
                    adding = false
                    val mic = Manifest.permission.RECORD_AUDIO
                    if (context.checkSelfPermission(mic) == PackageManager.PERMISSION_GRANTED) startRecording()
                    else permission.launch(mic)
                }) { Text("تسجيل صوت جديد") }
            }
        },
        confirmButton = { TextButton(onClick = { adding = false }) { Text("إغلاق") } }
    )

    val path = audio
    if (path != null) SoundDialog(
        editing, path, image, length, categories,
        onPickImage = { pickImage.launch(arrayOf("image/*")) },
        onSave = { s ->
            val old = editing
            if (old != null && old.image != s.image) Store.delete(old.image)
            update(if (old == null) sounds + s else sounds.map { if (it.id == s.id) s else it })
            filter = "الكل"
            close()
        },
        onDelete = {
            editing?.let { old ->
                Store.delete(old.audio)
                Store.delete(old.image)
                if (image != old.image) Store.delete(image)
                update(sounds.filter { it.id != old.id })
                filter = "الكل"
            }
            close()
        },
        onDismiss = {
            if (image != editing?.image) Store.delete(image)
            if (editing == null) Store.delete(audio)
            close()
        }
    )

    if (settings) SettingsDialog(
        columns, accent,
        onColumns = {
            columns = it
            Store.prefs(context).edit().putInt("columns", it).apply()
        },
        onAccent = onAccent,
        onDismiss = { settings = false }
    )
}

@Composable
fun SoundButton(s: Sound, playing: Boolean, onClick: () -> Unit, onLong: () -> Unit) {
    val bitmap = remember(s.image) {
        s.image?.let { p ->
            val o = BitmapFactory.Options()
            o.inJustDecodeBounds = true
            BitmapFactory.decodeFile(p, o)
            o.inSampleSize = (maxOf(o.outWidth, o.outHeight) / 400).coerceAtLeast(1)
            o.inJustDecodeBounds = false
            BitmapFactory.decodeFile(p, o)?.asImageBitmap()
        }
    }
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (playing) colors.primary else colors.surfaceVariant)
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) Image(bitmap, s.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text(s.name.take(1), fontSize = 36.sp, color = colors.onSurface)
        }
        Text(
            (if (s.favorite) "★ " else "") + s.name,
            maxLines = 2, fontSize = 13.sp, textAlign = TextAlign.Center,
            color = if (playing) colors.onPrimary else colors.onSurface
        )
    }
}
