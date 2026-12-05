# Control de gastos — Android

Proyecto Android nativo en Kotlin + Jetpack Compose.

## Incluye
- Registro de descripción, fecha, categoría y precio en soles.
- Categorías: Mercado, Pasaje, Educación, Servicio y Otros.
- Resumen del día y del mes.
- Reporte acumulado y gráfico circular por categoría.
- Exportación a Excel (.xlsx) con dos hojas: detalle de gastos y resumen mensual.
- Gráfico de barras comparativo de los últimos seis meses, incluyendo meses sin gastos.
- Historial con búsqueda y filtro por categoría.
- Eliminación de registros.
- Persistencia local mediante SharedPreferences (no requiere Internet).
- Barra de estado negra para mantener visibles los iconos del teléfono.

## Generar el APK
1. Instala Android Studio en una computadora.
2. Abre esta carpeta desde Android Studio.
3. Espera a que termine la sincronización de Gradle.
4. Selecciona **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Android Studio generará el APK en `app/build/outputs/apk/debug/app-debug.apk`.

Para instalarlo, transfiere el APK al teléfono y autoriza la instalación desde esa fuente cuando Android lo solicite.

## Nota
Este paquete contiene el proyecto fuente listo para abrir y compilar en Android Studio; no es todavía un APK compilado. Los registros se guardan únicamente en el almacenamiento privado de la aplicación en ese teléfono. Desinstalar la app o borrar sus datos elimina esos registros; La exportación a Excel permite guardar una copia de los gastos desde la pantalla Reportes. La app continúa almacenando los datos localmente.

## Generar el APK automáticamente con GitHub Actions

1. Crea un repositorio nuevo en GitHub, por ejemplo `control-de-gastos`.
2. Descomprime este proyecto y sube **el contenido de la carpeta** al repositorio (la carpeta `.github/workflows` debe quedar en la raíz).
3. En GitHub, abre la pestaña **Actions** y habilita los workflows si GitHub lo solicita.
4. Entra al workflow **Generar APK Android** y pulsa **Run workflow**. También se ejecuta automáticamente al subir cambios a `main` o `master`.
5. Cuando termine correctamente, abre la ejecución y descarga el artefacto **Control-de-Gastos-APK** en la sección **Artifacts**.
6. Descomprime el artefacto descargado: dentro estará `app-debug.apk`.

Este workflow compila un APK de depuración instalable y lo conserva como artefacto de GitHub Actions durante 30 días. No requiere publicar claves privadas ni configurar secretos. La compilación ocurre en los servidores de GitHub; la aplicación sigue guardando los gastos localmente y no necesita Internet para su uso normal.

**Nota:** el APK de depuración es adecuado para pruebas e instalación personal. Para publicar la aplicación en Google Play se debe preparar una versión `release` y firmarla con una clave privada protegida.


## Icono de la aplicación

Se integró el icono azul marino y dorado de Control de gastos como icono de inicio (legacy y adaptive icon). El AndroidManifest.xml ya referencia `@mipmap/ic_launcher` y `@mipmap/ic_launcher_round`.
