<div align="center">

# SimpleFX Trade

**Terminal móvil para analizar cotizaciones y gestionar operaciones de SimpleFX desde Android.**

Consulta instrumentos y precios en vivo, calcula niveles de riesgo, prepara órdenes límite y supervisa posiciones en una aplicación nativa con Kotlin y Jetpack Compose.

[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)

</div>

---

## Acerca del proyecto

SimpleFX Trade es una app Android para consultar mercados y administrar operaciones de una cuenta **SimpleFX** conectada por API. Está organizada en una pantalla de trading y otra de posiciones, con ajustes de cuenta, cotizaciones en vivo y visualizaciones de capital y gráficos.

La aplicación incluye funciones de envío y cierre de órdenes. Requiere credenciales de SimpleFX para acceder a la cuenta y operar; no es una plataforma de simulación. Revisa cuidadosamente cada acción antes de confirmarla.

## Funcionalidades

### Mercado e instrumentos

- Catálogo de instrumentos y búsqueda por categorías: Forex, cripto, índices, materias primas, acciones y favoritos.
- Cotizaciones bid/ask en vivo mediante WebSocket de SimpleFX, con estado de conexión y reconexión.
- Consulta de velas históricas para el gráfico y selección de temporalidades **1m, 5m, 15m y 1H**.
- Favoritos para acceder rápidamente a instrumentos de interés.

La disponibilidad de símbolos, precios, temporalidades y datos depende de SimpleFX y de la cuenta.

### Preparación de órdenes

- Selección de lado **BUY LIMIT** o **SELL LIMIT**.
- Cálculo de Stop Loss y Take Profit a partir de la entrada, la distancia o ratio configurado, el tamaño de lote y los datos del instrumento.
- Vista previa del beneficio/pérdida estimados antes de enviar la orden.
- Compatibilidad con cálculo de niveles mediante **ORB (Opening Range Breakout)** y elección de modo de ejecución del Take Profit.
- Diálogo de confirmación previo al envío de órdenes límite.

### Posiciones y capital

- Consulta de cuentas y selección de la cuenta activa.
- Panel de capital con balance, equity y PnL flotante.
- Visualización de posiciones activas, métricas y gráficos de precios.
- Cierre completo o parcial de posiciones, sujeto a las reglas de la cuenta y al volumen mínimo permitido.
- Historial local de equity y resumen de capital.

### Alertas y ajustes

- Alertas locales vinculadas a eventos y objetivos de Take Profit.
- Opción para notificar al alcanzar el objetivo o gestionar el cierre de acuerdo con la configuración de la aplicación.
- Preferencias para tamaño de lote, ratio de riesgo, tema visual y notificaciones.
- Temas de terminal seleccionables.

## Seguridad de credenciales

La app utiliza el **API Key ID** y **API Secret** de SimpleFX para autenticar solicitudes de cuenta y trading. Configura únicamente las credenciales necesarias, utiliza permisos mínimos y no compartas claves, secretos, tokens, logs ni capturas que puedan contenerlos. Revisa el código y la configuración antes de compilar o instalar la app.

Una clave de trading permite realizar acciones sobre la cuenta según los permisos concedidos. Desactiva cualquier permiso que no sea necesario; nunca habilites retiros desde una clave usada por una aplicación móvil.

## Descargar e instalar

Consulta [Releases](https://github.com/nanowrg/Simplefx-Trade-/releases) para ver si hay paquetes publicados. También puedes compilar la app siguiendo las instrucciones siguientes.

## Requisitos de desarrollo

- Android Studio compatible con Android Gradle Plugin **9.1.1**.
- **JDK 21** y Android SDK con API 36.
- Android **7.0 (API 24)** o posterior para ejecutar la aplicación.

## Compilar y probar

```bash
git clone https://github.com/nanowrg/Simplefx-Trade-.git
cd Simplefx-Trade-
./gradlew assembleDebug
```

En Windows, usa `gradlew.bat assembleDebug`. El APK de depuración se genera en `app/build/outputs/apk/debug/`.

Para ejecutar las pruebas unitarias:

```bash
./gradlew test
```

## Estructura del proyecto

```text
app/src/main/java/com/example/
├── data/
│   ├── local/       # Preferencias locales
│   ├── remote/      # API REST y cliente de cotizaciones WebSocket
│   └── repository/  # Acceso a datos de trading
├── domain/model/    # Instrumentos, posiciones, cotizaciones y cálculos
├── service/         # Servicio de seguimiento de alertas y notificaciones
└── ui/
    ├── screens/     # Trading, posiciones y configuración
    ├── components/  # Gráficos, formularios y componentes de cuenta
    └── theme/       # Temas y estilos visuales
```

## Tecnologías

- Kotlin y Jetpack Compose / Material 3
- Kotlin Coroutines y Flow
- Retrofit, OkHttp y Moshi
- AndroidX Navigation y DataStore Preferences
- Gradle Kotlin DSL y GitHub Actions

## Contribuciones

Para reportar un problema o sugerir una mejora, abre un [Issue](https://github.com/nanowrg/Simplefx-Trade-/issues). Elimina antes cualquier credencial, token, dato de cuenta o información personal de los logs y capturas.

## Aviso de riesgo

Los mercados financieros y el uso de apalancamiento implican riesgo de pérdida. Las cotizaciones pueden retrasarse o diferir de las condiciones de ejecución reales. Esta app es una herramienta técnica, no proporciona asesoramiento financiero ni garantiza resultados. El usuario es responsable de verificar la cuenta, los precios, el tamaño, el Stop Loss y el Take Profit antes de confirmar una orden.

---

<!-- AUTO-UPDATE:START -->
## Novedades y última compilación

| Campo | Detalle |
| --- | --- |
| **Última versión** | `v1.0.11` |
| **Última actualización** | 2026-12-28 20:04 UTC |
| **Origen de compilación** | Automática (`push` a `main`) |
| **Descargas** | [Releases de nanowrg/Simplefx-Trade-](https://github.com/nanowrg/Simplefx-Trade-/releases/latest) |

### Cambios recientes

- `2026-12-28` · feat(update): add in-app update check and installation mechanism (`2df2247`)
- `2026-12-27` · feat(strategy): add ORB Evo chart snapshot and market sessions (`1bb038b`)
- `2026-12-24` · refactor: update iOS-inspired theme colors and card styles (`736b4a7`)
- `2026-12-23` · refactor(ui): enhance expressive glassmorphism styling across components (`87cde4b`)
- `2026-12-23` · feat(ui): enhance bento design system and trade components (`e68861b`)
- `2026-12-23` · feat(ui): add liquid pulse halo effects and update themes (`313b3c5`)
- `2026-12-23` · feat(ui): enhance material cards with liquid glass effects and animations (`599ef60`)
- `2026-12-23` · feat(ui): add bento gradient styling to trade cards and surfaces (`47fdc40`)

<!-- AUTO-UPDATE:END -->
