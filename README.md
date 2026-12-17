# Retro Anime TV

Launcher ligero para Android TV y TV Box, escrito en Kotlin nativo.

## Funciones incluidas
- Pantalla de inicio para control remoto con navegación por foco.
- Aplicaciones instaladas detectadas mediante lanzadores Android TV y móviles.
- Favoritos, búsqueda, orden alfabético y filtro por categoría.
- Cinco apariencias: Sakura Dream, Magical Pop, Neo Shōnen, Cyber Ronin y Dark Classic.
- Ocultar aplicaciones y restaurar la lista.
- Acceso a ajustes del sistema e información básica del dispositivo.
- Preferencias guardadas localmente.

## Compilar
El workflow **Android CI** compila con JDK 17, Gradle 8.9 y Android SDK 35. El APK de salida se llama `RetroAnimeTV.apk`.

## Nota
El proyecto está diseñado para instalación directa en TV Box. La firma inicial de CI es de depuración; para actualizaciones firmadas de forma persistente se configurará una clave de lanzamiento privada en GitHub Actions.


CI is configured for automated APK verification.
