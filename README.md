IMPORTANTE: Todos los archivos se ejecutaron con elmentos que vienen denrtro de la instalación de Oracle Forms & Reports 12c, otra versiones pueden presentar fallas.
IMPORTANTE: Todas las rutas de archivos .exe y .jar son las que vienen por predeterminado en i¿la instalación de Oracle Formas & Reports 12c.

Cómo usar?

Primeramente, es importante aclarar que ambos códigos analizan archivos con extensión .xml, adicional al .fmb en el caso de las formas, esto se da debido a que se tanto formas como reportes se conviertieron a formato xml para una validación más amigable.

Para lograr esta conversion, se puede por medio de Forms Builder y así mismo, del Reports Builder, o en su defecto para poder realizar de forma masiva, este proceso se puede realizar por medio de las siguietnes líneas de código:

Para Formas:
"D:\oracle\middleware\oracle_home\oracle_common\jdk\bin\java.exe" -cp "D:\oracle\middleware\oracle_home\forms\java\frmall.jar;D:\oracle\middleware\oracle_home\oracle_common\modules\oracle.xdk\xmlparserv2.jar;D:\oracle\middleware\oracle_home\jlib\frmjdapi.jar;D:\oracle\middleware\oracle_home\jlib\frmxmltools.jar" oracle.forms.util.xmltools.Forms2XML "D:\ruta\a\la\forma"

Para Reportes:
"D:\oracle\middleware\oracle_home\bin\rwconverter.bat" stype=rdffile source="D:\ruta\al\archivo\rdf" dtype=xmlfile dest="D:\ruta\destino\para\archivo\xml" batch=yes

Una vez convertidos los archivos, se debe compilar ambos códigos, para ello, se utiliza la siguientes líneas de código por consola:

Para Formas:
"D:\oracle\middleware\oracle_home\oracle_common\jdk\bin\javac.exe" -cp ".;D:\oracle\middleware\oracle_home\forms\java\frmall.jar;D:\oracle\middleware\oracle_home\jlib\frmjdapi.jar" InventarioFormas.java

Para Reportes:
"D:\oracle\middleware\oracle_home\oracle_common\jdk\bin\javac.exe" -cp ".;D:\oracle\middleware\oracle_home\forms\java\frmall.jar" InventarioReportes.java

Una vez compilada, podemos proceder con la ejecución de los códigos de manera masiva, para ello, se utilizan los sigueitne comandos por consola:

Para Formas:
"D:\oracle\middleware\oracle_home\oracle_common\jdk\bin\java.exe" -cp ".;D:\oracle\middleware\oracle_home\forms\java\frmall.jar;D:\oracle\middleware\oracle_home\jlib\frmjdapi.jar" InventarioFormas "D:\ruta\al\directorio\de\formas" > inventarioFormas.txt

Para Reportes:
"D:\oracle\middleware\oracle_home\oracle_common\jdk\bin\java.exe" -cp ".;D:\oracle\middleware\oracle_home\forms\java\frmall.jar" InventarioReportes "D:\ruta\al\directorio\de\reportes" > inventarioReportes.txt
