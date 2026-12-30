# Irrumpe

App Android en Kotlin: cada notificación invade la pantalla con un marco animado y una ✕ en la esquina para quitarlo. Cuatro marcos (Aurora, Oro Real, Neón, Jardín), sin librerías externas.

`minSdk 26` · `target 36` · JDK 17 · Gradle 9.9.4 · AGP 9.5.3 (Kotlin integrado)

## Compilar en GitHub Actions

Desde la carpeta del proyecto, con un repo vacío ya creado en GitHub:

```bash
git init -b main
git add .
git commit -m "Irrumpe 1.0"
git remote add origin git@github.com:TU_USUARIO/irrumpe.git
git push -u origin main
```

Ve a **Actions → APK → la ejecución → Artifacts** y descarga `irrumpe.apk`.
El workflow está en `.github/workflows/android.yml` (`.github` es una carpeta oculta: comprueba que subió).

En local, con el SDK de Android instalado: `./gradlew :app:assembleDebug`
(sale en `app/build/outputs/apk/debug/app-debug.apk`).

## Instalar y dar permisos

**Desde el teléfono:** instala el APK, abre Irrumpe y activa **Leer notificaciones** y **Mostrar sobre otras apps**.
Si sale «Ajuste restringido» (APK instalado fuera de una tienda): intenta activar el permiso, cierra el aviso, ve a la info de la app → ⋮ → **Permitir ajustes restringidos** y vuelve a activarlo.

**Con adb**, sin tocar Ajustes:

```bash
adb install -r irrumpe.apk
adb shell appops set com.irrumpe.app SYSTEM_ALERT_WINDOW allow
adb shell cmd notification allow_listener com.irrumpe.app/com.irrumpe.app.NotifListener
```

## Probar en un minuto

1. Abre la app y toca **Ver marco** (solo necesita «Mostrar sobre otras apps»).
2. Toca **Prueba real (5 s)** y bloquea el teléfono.
3. O lanza una notificación desde la terminal:

```bash
adb shell "cmd notification post -S bigtext -t 'Hola' prueba 'Esto es una prueba'"
```

## Cómo se comporta

- La **✕** (o deslizar la tarjeta) quita el marco. La notificación sigue en la barra, salvo que actives «La ✕ también la borra».
- Si llegan varias, se encolan («+N más», «Cerrar todas»).
- Con el teléfono bloqueado enciende la pantalla; el contenido se oculta por defecto.
- **No invaden:** llamadas, alarmas, navegación, música, descargas, notificaciones fijas, silenciosas (con «Solo importantes») ni lo que bloquee «No molestar».

## Si algo no sale

- Revisa los dos permisos, el interruptor principal y que «No molestar» esté apagado.
- Xiaomi / Redmi / POCO: en los permisos de la app, activa **Mostrar en pantalla de bloqueo** y **Abrir ventanas en segundo plano**.
- Si tras unas horas deja de avisar, quita la optimización de batería a Irrumpe (habitual en algunos fabricantes).
- Android 15+ oculta a apps como esta el texto de las notificaciones con códigos de verificación.

## Dónde tocar

| Quiero… | Archivo (en `app/src/main/java/com/irrumpe/app/`) |
|---|---|
| Añadir o cambiar un marco | `ui/FrameStyle.kt` y `ui/FrameRenderer.kt` |
| Cambiar la tarjeta y la ✕ | `ui/InvasionView.kt` |
| Decidir qué notificaciones invaden | `NotificationFilter.kt` |
| Cambiar los valores por defecto | `Prefs.kt` |

## Firma

`app/debug.keystore` es una clave de depuración **pública** (contraseña `android`), para que cada APK de CI se instale encima del anterior. Para publicar, usa tu propia clave y guárdala en los secretos del repo.
