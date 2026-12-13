package com.example.pz10gallery
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
class MainActivity : ComponentActivity() {
 private var revision by mutableIntStateOf(0)
 override fun onResume() { super.onResume(); revision++ }
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { MaterialTheme { GalleryScreen(revision) } } }
}
@Composable fun GalleryScreen(revision: Int) {
 val context = LocalContext.current
 val scope = rememberCoroutineScope()
 val loader = remember { ImageLoader.Builder(context).components { add(VideoFrameDecoder.Factory()) }.build() }
 var tab by rememberSaveable { mutableIntStateOf(0) }
 var refresh by remember { mutableIntStateOf(0) }
 var media by remember { mutableStateOf(emptyList<MediaEntry>()) }
 var selected by remember { mutableStateOf<MediaEntry?>(null) }
 var pendingUri by rememberSaveable { mutableStateOf<String?>(null) }
 val permissions = when {
  Build.VERSION.SDK_INT >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VIDEO,Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
  Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VIDEO)
  else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
 }
 fun message(text: String) { Toast.makeText(context,text,Toast.LENGTH_SHORT).show() }
 val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
 val delete = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { refresh++; selected = null }
 fun finishCapture(ok: Boolean) {
  if(!ok) pendingUri?.let { runCatching { context.contentResolver.delete(Uri.parse(it),null,null) } }
  pendingUri = null; refresh++
 }
 val photo = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { finishCapture(it) }
 val video = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { finishCapture(it) }
 fun capture(isVideo: Boolean) {
  try {
   val uri = createMedia(context,isVideo,"capture_${System.currentTimeMillis()}." + if(isVideo) "mp4" else "jpg") ?: error("Нет файла")
   pendingUri = uri.toString()
   if(isVideo) video.launch(uri) else photo.launch(uri)
  } catch(e: Exception) { finishCapture(false); message("Камера недоступна") }
 }
 LaunchedEffect(Unit) { if(permissions.none { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) request.launch(permissions) }
 LaunchedEffect(revision,refresh) { media = withContext(Dispatchers.IO) { loadMedia(context) } }
 val filtered = media.filter { tab == 0 || (tab == 1 && !it.video) || (tab == 2 && it.video) }
 Column(Modifier.fillMaxSize().systemBarsPadding().padding(12.dp)) {
  Text("Моя галерея", style = MaterialTheme.typography.headlineMedium)
  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
   TextButton(onClick = { capture(false) }) { Text("Фото") }
   TextButton(onClick = { capture(true) }) { Text("Видео") }
   TextButton(onClick = { request.launch(permissions) }) { Text("Доступ") }
   TextButton(onClick = { refresh++ }) { Text("Обновить") }
  }
  TabRow(selectedTabIndex = tab) { listOf("Все","Фото","Видео").forEachIndexed { i,label -> Tab(selected = tab == i,onClick = { tab = i },text = { Text(label) }) } }
  if(filtered.isEmpty()) Text("Медиафайлы не найдены. Проверьте доступ или сделайте снимок.",Modifier.padding(16.dp))
  LazyVerticalGrid(columns = GridCells.Fixed(3), contentPadding = PaddingValues(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
   items(filtered,key = { it.uri.toString() }) { item ->
    Box(Modifier.aspectRatio(1f).clickable { selected = item }) {
     AsyncImage(model = item.uri,contentDescription = item.name,imageLoader = loader,modifier = Modifier.fillMaxSize(),contentScale = ContentScale.Crop)
     if(item.video) Text("▶",Modifier.align(Alignment.Center),color = androidx.compose.ui.graphics.Color.White)
    }
   }
  }
 }
 selected?.let { item ->
  AlertDialog(onDismissRequest = { selected = null },title = { Text(item.name) },text = {
   Column {
    AsyncImage(model = item.uri,contentDescription = item.name,imageLoader = loader,modifier = Modifier.fillMaxWidth().heightIn(max = 350.dp))
    if(item.video) Button(onClick = { try { context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(item.uri,"video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) } catch(e: Exception) { message("Нет видеоплеера") } }) { Text("Воспроизвести") }
    TextButton(onClick = { scope.launch { try { withContext(Dispatchers.IO) { copyMedia(context,item) }; refresh++; message("Копия сохранена") } catch(e: Exception) { message("Ошибка копирования") } } }) { Text("Копировать") }
    TextButton(onClick = { try {
     val sender = MediaStore.createDeleteRequest(context.contentResolver,listOf(item.uri)).intentSender
     delete.launch(IntentSenderRequest.Builder(sender).build())
    } catch(e: Exception) { message("Удаление недоступно") } }) { Text("Удалить") }
   }
  },confirmButton = { TextButton(onClick = { selected = null }) { Text("Закрыть") } })
 }
}
