package com.example.pz10gallery
import android.content.*
import android.net.Uri
import android.provider.MediaStore
fun loadMedia(context: Context): List<MediaEntry> {
 val result = mutableListOf<MediaEntry>()
 val collections = listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI to false, MediaStore.Video.Media.EXTERNAL_CONTENT_URI to true)
 for((uri,video) in collections) {
  try { context.contentResolver.query(uri, arrayOf("_id", "_display_name", "date_added"), null, null, null)?.use { c ->
   while(c.moveToNext()) result.add(MediaEntry(ContentUris.withAppendedId(uri,c.getLong(0)),c.getString(1) ?: "Медиа",video,c.getLong(2)))
  } } catch(e: SecurityException) { }
 }
 return result.sortedByDescending { it.date }
}
fun createMedia(context: Context, video: Boolean, name: String): Uri? {
 val collection = if(video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
 val values = ContentValues().apply {
  put(MediaStore.MediaColumns.DISPLAY_NAME,name)
  put(MediaStore.MediaColumns.MIME_TYPE, if(video) "video/mp4" else "image/jpeg")
  put(MediaStore.MediaColumns.RELATIVE_PATH, if(video) "Movies/PZ10" else "Pictures/PZ10")
 }
 return context.contentResolver.insert(collection,values)
}
fun copyMedia(context: Context, item: MediaEntry) {
 val resolver = context.contentResolver
 val collection = if(item.video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
 val values = ContentValues().apply {
  put(MediaStore.MediaColumns.DISPLAY_NAME,"copy_${System.currentTimeMillis()}_${item.name}")
  put(MediaStore.MediaColumns.MIME_TYPE,resolver.getType(item.uri) ?: if(item.video) "video/mp4" else "image/jpeg")
  put(MediaStore.MediaColumns.RELATIVE_PATH,if(item.video) "Movies/PZ10" else "Pictures/PZ10")
  put(MediaStore.MediaColumns.IS_PENDING,1)
 }
 val dest = resolver.insert(collection,values) ?: error("Не удалось создать файл")
 try {
  resolver.openInputStream(item.uri)!!.use { input -> resolver.openOutputStream(dest)!!.use { output -> input.copyTo(output) } }
  resolver.update(dest,ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING,0) },null,null)
 } catch(e: Exception) { resolver.delete(dest,null,null); throw e }
}
