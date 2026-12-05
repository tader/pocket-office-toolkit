package nl.tader.example
import android.os.Bundle
import android.view.View
import android.widget.EditText
import nl.tader.toolkit.*
class MainActivity:EpocActivity(){override fun onCreate(state:Bundle?){super.onCreate(state);val notes=object:EpocApp{override val name="Notes";override fun create(host:EpocHost):View{host.commands(emptyList());return host.shell(name,EditText(host.activity).apply{hint="Eigen app met de EPOC-toolkit"},emptyList())}};apps.add(notes);open(notes)}}
