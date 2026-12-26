package velunara.design
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
@Composable fun VSetting(title: String, description: String, action: String, onAction: () -> Unit) {
 Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
 Text(title, style=MaterialTheme.typography.titleMedium)
 Text(description, style=MaterialTheme.typography.bodyMedium)
 TextButton(onClick=onAction, modifier=Modifier.align(Alignment.End)){Text(action)}
 } }
}
@Composable fun VSearch(value:String,onChange:(String)->Unit,onGo:()->Unit){
 Column { OutlinedTextField(value,onChange,Modifier.fillMaxWidth(),singleLine=true,label={Text("Buscar o escribir URL")}); Button(onClick=onGo){Text("Ir")} }
}
@Composable fun VStatus(message:String, retry:(()->Unit)?=null){
 Column(Modifier.padding(16.dp)){Text(message); if(retry!=null) TextButton(onClick=retry){Text("Reintentar")} }
}
@Composable fun VTab(title:String, selected:Boolean, onOpen:()->Unit,onClose:()->Unit){
 Card(Modifier.fillMaxWidth().clickable(onClick=onOpen),colors=CardDefaults.cardColors(containerColor=if(selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) { Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Text(title,Modifier.weight(1f),maxLines=2);TextButton(onClick=onClose){Text("Cerrar")}} }
}
