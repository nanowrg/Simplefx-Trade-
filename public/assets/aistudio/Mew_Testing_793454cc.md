//@version=6
// © rangfern
// Mew Evo — Fusión de Mew + ORB Evo v4
// · Mew completo (EMA, setups, dashboard) → no-índices, SOLO en 1m / 5m / 15m
// · Divergencias Mew                      → no-índices, cualquier TF (como en Mew original)
// · RSI + niveles + fills                 → universal, siempre visible
// · ORB Evo completo                      → solo índices, force_overlay
// · EMA 200 1H                            → solo índices
// · Historial                              → 5 últimas completas; anteriores WIN + R / LOSE / NO ENTRY
// · Dashboard                              → WIN / LOSE / NO ENTRY / TP2 / WIN RATE / R PROM REAL + sesiones + trades/sem
// · Oro (XAU/GOLD/ORO)                    → siempre tratado como NO-índice
// · Historial: procesa todas las velas cargadas; seleccionar 99.000 barras en Pine Studio.
//   El código no puede cargar velas que el gráfico/proveedor todavía no haya entregado.
// · Las estadísticas recorren todo el historial cargado; los dibujos respetan el límite
//   de objetos de Pine (500 por tipo), así que las etiquetas visuales más antiguas pueden depurarse.
indicator("Mew Evo", shorttitle="Mew Evo", overlay=false, format=format.price, max_lines_count=500, max_labels_count=500, max_boxes_count=500)

// ═══════════════════════════════════════════════════════════════════════════
// 01 · MEW · LÓGICA Y SALIDA REALISTA
// ═══════════════════════════════════════════════════════════════════════════
groupLogic = "01 · MEW · Lógica"
emaLength1m = input.int(15, "EMA 1m", minval=1, group=groupLogic)
emaLength5m = input.int(12, "EMA 5m", minval=1, group=groupLogic)
emaLength15m = input.int(9, "EMA 15m", minval=1, group=groupLogic)
rsiLength = input.int(14, "Periodo RSI", minval=1, group=groupLogic)
rsiOB = input.float(70.0, "RSI sobrecompra", minval=0.0, maxval=100.0, step=0.1, group=groupLogic)
rsiMid = input.float(50.0, "RSI nivel medio", minval=0.0, maxval=100.0, step=0.1, group=groupLogic)
rsiOS = input.float(30.0, "RSI sobreventa", minval=0.0, maxval=100.0, step=0.1, group=groupLogic)
lbL = input.int(5, "Pivote barras izquierda", minval=1, maxval=4999, group=groupLogic)
lbR = input.int(3, "Pivote barras derecha", minval=1, maxval=4999, group=groupLogic)
tp1R = input.float(1.0, "Distancia TP1 (R)", minval=0.1, step=0.1, group=groupLogic)
tp2R = input.float(2.0, "Distancia TP2 (R)", minval=0.1, step=0.1, group=groupLogic)
partialPct = input.float(80.0, "Parcial en TP2 (%)", minval=0.0, maxval=100.0, step=5.0, group=groupLogic)
beAfterTp1 = input.bool(true, "REAL: proteger en Entry tras TP1", group=groupLogic)

// ═══════════════════════════════════════════════════════════════════════════
// 02 · MEW · EMA
// ═══════════════════════════════════════════════════════════════════════════
groupEMA = "02 · MEW · EMA"
showEMA = input.bool(true, "Mostrar EMA", group=groupEMA)
emaStyleInput = input.string("Línea", "Estilo EMA", options=["Línea", "Escalonada", "Cruz", "Círculos"], group=groupEMA)
emaColor = input.color(color.blue, "Color EMA", group=groupEMA)
emaWidth = input.int(2, "Grosor EMA", minval=1, maxval=5, group=groupEMA)

// ═══════════════════════════════════════════════════════════════════════════
// 03 · MEW · RSI Y NIVELES
// ═══════════════════════════════════════════════════════════════════════════
groupRSI = "03 · MEW · RSI y Niveles"
showRSI = input.bool(true, "Mostrar RSI", group=groupRSI)
rsiColor = input.color(#2962FF, "Color RSI", group=groupRSI)
rsiWidth = input.int(2, "Grosor RSI", minval=1, maxval=5, group=groupRSI)
rsiObTintColor = input.color(color.new(color.green, 40), "Tinte RSI · sobrecompra", group=groupRSI)
rsiOsTintColor = input.color(color.new(color.red, 40), "Tinte RSI · sobreventa", group=groupRSI)
showRsiLevels = input.bool(true, "Mostrar niveles RSI", group=groupRSI)
rsiObColor = input.color(color.gray, "Color nivel sobrecompra", group=groupRSI)
rsiMidColor = input.color(color.gray, "Color nivel medio", group=groupRSI)
rsiOsColor = input.color(color.gray, "Color nivel sobreventa", group=groupRSI)
rsiLevelWidth = input.int(1, "Grosor niveles RSI", minval=1, maxval=5, group=groupRSI)
showRsiFill = input.bool(true, "Mostrar relleno OB/OS", group=groupRSI)
rsiObFillTop = input.color(color.new(color.green, 0), "OB color superior", group=groupRSI)
rsiObFillBottom = input.color(color.new(color.green, 100), "OB color inferior", group=groupRSI)
rsiOsFillTop = input.color(color.new(color.red, 100), "OS color superior", group=groupRSI)
rsiOsFillBottom = input.color(color.new(color.red, 0), "OS color inferior", group=groupRSI)

// ═══════════════════════════════════════════════════════════════════════════
// 04 · MEW · DIVERGENCIAS
// ═══════════════════════════════════════════════════════════════════════════
groupDiv = "04 · MEW · Divergencias"
showDivLines = input.bool(true, "Mostrar líneas de divergencia", group=groupDiv)
bullHqColor = input.color(#93ff00, "LONG HQ", group=groupDiv)
bullNormalColor = input.color(color.new(#93ff00, 55), "LONG Normal", group=groupDiv)
bearHqColor = input.color(#e91e63, "SHORT HQ", group=groupDiv)
bearNormalColor = input.color(color.new(#e91e63, 55), "SHORT Normal", group=groupDiv)
divNormalWidth = input.int(1, "Grosor Normal", minval=1, maxval=5, group=groupDiv)
divHqWidth = input.int(2, "Grosor HQ", minval=1, maxval=5, group=groupDiv)

// ═══════════════════════════════════════════════════════════════════════════
// 05 · MEW · ZONAS LONG / SHORT
// ═══════════════════════════════════════════════════════════════════════════
groupBoxes = "05 · MEW · Zonas LONG / SHORT"
showTradeBoxes = input.bool(true, "Mostrar zonas riesgo/beneficio", group=groupBoxes)
longProfitBg = input.color(color.new(color.green, 88), "LONG beneficio · relleno", group=groupBoxes)
longProfitBorder = input.color(color.new(color.green, 65), "LONG beneficio · borde", group=groupBoxes)
longRiskBg = input.color(color.new(color.red, 86), "LONG riesgo · relleno", group=groupBoxes)
longRiskBorder = input.color(color.new(color.red, 60), "LONG riesgo · borde", group=groupBoxes)
shortProfitBg = input.color(color.new(color.green, 88), "SHORT beneficio · relleno", group=groupBoxes)
shortProfitBorder = input.color(color.new(color.green, 65), "SHORT beneficio · borde", group=groupBoxes)
shortRiskBg = input.color(color.new(color.red, 86), "SHORT riesgo · relleno", group=groupBoxes)
shortRiskBorder = input.color(color.new(color.red, 60), "SHORT riesgo · borde", group=groupBoxes)

// ═══════════════════════════════════════════════════════════════════════════
// 06 · MEW · LÍNEAS ENTRY / SL / TP
// ═══════════════════════════════════════════════════════════════════════════
groupLines = "06 · MEW · Líneas Entry / SL / TP"
showTradeLines = input.bool(true, "Mostrar líneas de operación", group=groupLines)
entryLineColor = input.color(color.white, "Entry · color", group=groupLines)
entryLineWidth = input.int(2, "Entry · grosor", minval=1, maxval=5, group=groupLines)
entryLineStyleInput = input.string("Sólida", "Entry · estilo", options=["Sólida", "Discontinua", "Punteada"], group=groupLines)
slLineColor = input.color(color.red, "SL · color", group=groupLines)
slLineWidth = input.int(2, "SL · grosor", minval=1, maxval=5, group=groupLines)
slLineStyleInput = input.string("Sólida", "SL · estilo", options=["Sólida", "Discontinua", "Punteada"], group=groupLines)
tp1LineColor = input.color(color.lime, "TP1 · color", group=groupLines)
tp1LineWidth = input.int(2, "TP1 · grosor", minval=1, maxval=5, group=groupLines)
tp1LineStyleInput = input.string("Sólida", "TP1 · estilo", options=["Sólida", "Discontinua", "Punteada"], group=groupLines)
tp2LineColor = input.color(color.green, "TP2 · color", group=groupLines)
tp2LineWidth = input.int(2, "TP2 · grosor", minval=1, maxval=5, group=groupLines)
tp2LineStyleInput = input.string("Sólida", "TP2 · estilo", options=["Sólida", "Discontinua", "Punteada"], group=groupLines)

// ═══════════════════════════════════════════════════════════════════════════
// 07 · MEW · ETIQUETAS DE PRECIO
// ═══════════════════════════════════════════════════════════════════════════
groupLabels = "07 · MEW · Etiquetas de Precio"
priceLabelPosition = input.string("Izquierda", "Posición", options=["Izquierda", "Derecha"], group=groupLabels)
priceLabelSizeInput = input.string("Pequeña", "Tamaño", options=["Minúscula", "Pequeña", "Normal", "Grande"], group=groupLabels)
showSetupInEntryLabel = input.bool(true, "Mostrar tipo de setup mientras Entry está pendiente", group=groupLabels)
showEntryLabel = input.bool(true, "Mostrar Entry", group=groupLabels)
entryLabelBg = input.color(color.gray, "Entry pendiente · fondo", group=groupLabels)
entryFilledLabelBg = input.color(color.blue, "Entry ejecutada · fondo", group=groupLabels)
entryLabelText = input.color(color.white, "Entry · texto", group=groupLabels)
showSlLabel = input.bool(true, "Mostrar SL", group=groupLabels)
slLabelBg = input.color(color.red, "SL · fondo", group=groupLabels)
slLabelText = input.color(color.white, "SL · texto", group=groupLabels)
showTp1Label = input.bool(true, "Mostrar TP1", group=groupLabels)
tp1LabelBg = input.color(color.lime, "TP1 · fondo", group=groupLabels)
tp1LabelText = input.color(color.black, "TP1 · texto", group=groupLabels)
showTp2Label = input.bool(true, "Mostrar TP2", group=groupLabels)
tp2LabelBg = input.color(color.green, "TP2 · fondo", group=groupLabels)
tp2LabelText = input.color(color.white, "TP2 · texto", group=groupLabels)

// ═══════════════════════════════════════════════════════════════════════════
// 08 · MEW · ETIQUETAS DE RESULTADO
// ═══════════════════════════════════════════════════════════════════════════
groupResults = "08 · MEW · Etiquetas de Resultado"
showWinLabel = input.bool(true, "Mostrar WIN", group=groupResults)
winLabelBg = input.color(color.lime, "WIN · fondo", group=groupResults)
winLabelText = input.color(color.black, "WIN · texto", group=groupResults)
showLoseLabel = input.bool(true, "Mostrar LOSE", group=groupResults)
loseLabelBg = input.color(color.red, "LOSE · fondo", group=groupResults)
loseLabelText = input.color(color.white, "LOSE · texto", group=groupResults)
showNoEntryLabel = input.bool(true, "Mostrar NO ENTRY", group=groupResults)
noEntryLabelBg = input.color(color.orange, "NO ENTRY · fondo", group=groupResults)
noEntryLabelText = input.color(color.white, "NO ENTRY · texto", group=groupResults)
resultLabelSizeInput = input.string("Normal", "Tamaño", options=["Minúscula", "Pequeña", "Normal", "Grande"], group=groupResults)

// ═══════════════════════════════════════════════════════════════════════════
// 09 · MEW · SESIONES (ESTADÍSTICAS)
// ═══════════════════════════════════════════════════════════════════════════
groupSessions = "09 · MEW · Sesiones (Stats)"
asiaSessionInput = input.session("2200-0700", "Asia", group=groupSessions)
lonSessionInput = input.session("0700-1300", "Londres", group=groupSessions)
nySessionInput = input.session("1300-2200", "Nueva York", group=groupSessions)
sessTzInput = input.string("UTC", "Zona horaria sesiones", group=groupSessions)

// ═══════════════════════════════════════════════════════════════════════════
// 10 · MEW · DASHBOARD · ESTILO
// ═══════════════════════════════════════════════════════════════════════════
groupDashStyle = "10 · MEW · Dashboard · Estilo"
showDashboard = input.bool(true, "Mostrar Dashboard", group=groupDashStyle)
dashboardPositionInput = input.string("Superior derecha", "Posición", options=["Superior izquierda", "Superior centro", "Superior derecha", "Centro izquierda", "Centro", "Centro derecha", "Inferior izquierda", "Inferior centro", "Inferior derecha"], group=groupDashStyle)
dashboardSizeInput = input.string("Pequeño", "Tamaño", options=["Minúsculo", "Pequeño", "Normal", "Grande"], group=groupDashStyle)
dashboardBg = input.color(color.new(#111827, 10), "Fondo", group=groupDashStyle)
dashboardHeaderBg = input.color(color.new(#374151, 0), "Fondo cabecera", group=groupDashStyle)
dashboardHeaderText = input.color(color.white, "Texto cabecera", group=groupDashStyle)
dashboardTextColor = input.color(color.white, "Texto etiquetas", group=groupDashStyle)
dashboardAccentColor = input.color(color.aqua, "Color destacado (TRADES / SEM)", group=groupDashStyle)
dashboardWinColor = input.color(color.lime, "WIN / Positivo", group=groupDashStyle)
dashboardLoseColor = input.color(color.red, "LOSE / Negativo", group=groupDashStyle)
dashboardTp2Color = input.color(color.green, "TP2", group=groupDashStyle)
dashboardBeColor = input.color(color.orange, "NO ENTRY / Neutro / BE", group=groupDashStyle)
dashboardBorderColor = input.color(color.new(color.white, 65), "Borde", group=groupDashStyle)
dashboardBorderWidth = input.int(1, "Grosor borde", minval=0, maxval=5, group=groupDashStyle)

// ═══════════════════════════════════════════════════════════════════════════
// 11 · MEW · DASHBOARD · QUÉ MOSTRAR
// ═══════════════════════════════════════════════════════════════════════════
groupDashItems = "11 · MEW · Dashboard · Qué Mostrar"
dashShowWin = input.bool(true, "WIN", group=groupDashItems)
dashShowLose = input.bool(true, "LOSE", group=groupDashItems)
dashShowNoEntry = input.bool(true, "NO ENTRY", group=groupDashItems)
dashShowTp2 = input.bool(true, "TP2 (conteo y %)", group=groupDashItems)
dashShowWinRate = input.bool(true, "WIN RATE", group=groupDashItems)
dashShowRealAvgR = input.bool(true, "R PROM. REAL (WINs TP2+runner)", group=groupDashItems)
dashShowTradesWeek = input.bool(true, "TRADES / SEM", group=groupDashItems)
dashShowSessions = input.bool(true, "Desglose por sesiones", group=groupDashItems)

// ═══════════════════════════════════════════════════════════════════════════
// 12 · ORB · VENTANA Y FILTROS
// ═══════════════════════════════════════════════════════════════════════════
orbTime = "12 · ORB · Ventana y Filtros"
useAutoSession = input.bool(true, "Calcular ventana automáticamente según índice", group=orbTime)
hStart = input.int(8, "Hora inicio (manual)", minval=0, maxval=23, group=orbTime)
mStart = input.int(30, "Minuto inicio (manual)", minval=0, maxval=59, group=orbTime)
hEnd = input.int(10, "Hora fin (manual)", minval=0, maxval=23, group=orbTime)
mEnd = input.int(0, "Minuto fin (manual)", minval=0, maxval=59, group=orbTime)
tzManual = input.string("UTC-5", "Zona horaria (manual)", group=orbTime)
atrLen = input.int(14, "ATR", minval=5, maxval=50, group=orbTime)
ampFactor = input.float(1.0, "Factor de amplitud", minval=0.5, maxval=2.0, step=0.05, group=orbTime)

// ═══════════════════════════════════════════════════════════════════════════
// 13 · ORB · VISUAL
// ═══════════════════════════════════════════════════════════════════════════
orbBoxGroup = "13 · ORB · Visual"
onlyToday = input.bool(true, "Mostrar solo caja actual", group=orbBoxGroup)
boxWidth = input.int(2, "Ancho borde caja", minval=1, maxval=4, group=orbBoxGroup)
neutralBg = input.color(color.new(#2196F3, 85), "Caja neutral", group=orbBoxGroup)
neutralBorder = input.color(#2196F3, "Borde neutral", group=orbBoxGroup)
longBg = input.color(color.new(color.green, 82), "Caja LONG", group=orbBoxGroup)
longBorder = input.color(color.green, "Borde LONG", group=orbBoxGroup)
shortBg = input.color(color.new(color.red, 82), "Caja SHORT", group=orbBoxGroup)
shortBorder = input.color(color.red, "Borde SHORT", group=orbBoxGroup)
noBreakBg = input.color(color.new(color.yellow, 82), "Caja sin ruptura", group=orbBoxGroup)
noBreakBorder = input.color(color.yellow, "Borde sin ruptura", group=orbBoxGroup)
showOrbEma200 = input.bool(true, "Mostrar EMA 200 1H", group=orbBoxGroup)
orbEma200Color = input.color(#2962FF, "Color EMA 200 1H", group=orbBoxGroup)
orbEma200Width = input.int(2, "Grosor EMA 200 1H", minval=1, maxval=5, group=orbBoxGroup)
orbAmpLabelBg = input.color(color.new(color.orange, 20), "Etiqueta amplitud · fondo", group=orbBoxGroup)
orbAmpLabelText = input.color(color.white, "Etiqueta amplitud · texto", group=orbBoxGroup)
orbWinColor = input.color(color.rgb(72, 122, 99), "Etiqueta WIN · fondo", group=orbBoxGroup)
orbLoseColor = input.color(color.rgb(139, 82, 86), "Etiqueta LOSE · fondo", group=orbBoxGroup)
orbTextColor = input.color(color.rgb(238, 242, 244), "Etiqueta WIN/LOSE · texto", group=orbBoxGroup)
orbExtUp05Color = input.color(color.new(color.green, 35), "Extensión +0.5x", group=orbBoxGroup)
orbExtUp10Color = input.color(color.new(color.red, 35), "Extensión +1.0x", group=orbBoxGroup)
orbExtDn05Color = input.color(color.new(color.green, 35), "Extensión -0.5x", group=orbBoxGroup)
orbExtDn10Color = input.color(color.new(color.red, 35), "Extensión -1.0x", group=orbBoxGroup)

// ═══════════════════════════════════════════════════════════════════════════
// HELPERS
// ═══════════════════════════════════════════════════════════════════════════
f_line_style(string styleName) =>
    styleName == "Discontinua" ? line.style_dashed : styleName == "Punteada" ? line.style_dotted : line.style_solid

f_label_size(string sizeName) =>
    sizeName == "Minúscula" ? size.tiny : sizeName == "Normal" ? size.normal : sizeName == "Grande" ? size.large : size.small

f_price_label_style(string side) =>
    side == "Izquierda" ? label.style_label_right : label.style_label_left

f_dashboard_position(string pos) =>
    switch pos
        "Superior izquierda" => position.top_left
        "Superior centro" => position.top_center
        "Superior derecha" => position.top_right
        "Centro izquierda" => position.middle_left
        "Centro" => position.middle_center
        "Centro derecha" => position.middle_right
        "Inferior izquierda" => position.bottom_left
        "Inferior centro" => position.bottom_center
        => position.bottom_right

f_table_size(string sizeName) =>
    sizeName == "Minúsculo" ? size.tiny : sizeName == "Normal" ? size.normal : sizeName == "Grande" ? size.large : size.small

f_time(int h, int m) =>
    str.tostring(h, "00") + str.tostring(m, "00")

f_fmt_r(float val) =>
    na(val) ? "—" : val > 0 ? "+" + str.tostring(val, "#.##") + "R" : val < 0 ? str.tostring(val, "#.##") + "R" : "0R"

entryLineStyle = f_line_style(entryLineStyleInput)
slLineStyle = f_line_style(slLineStyleInput)
tp1LineStyle = f_line_style(tp1LineStyleInput)
tp2LineStyle = f_line_style(tp2LineStyleInput)
priceLabelSize = f_label_size(priceLabelSizeInput)
resultLabelSize = f_label_size(resultLabelSizeInput)
priceLabelsOnLeft = priceLabelPosition == "Izquierda"
priceLabelStyle = f_price_label_style(priceLabelPosition)
dashboardPosition = f_dashboard_position(dashboardPositionInput)
dashboardTextSize = f_table_size(dashboardSizeInput)
tradeVisualsEnabled = true
float partialFrac = partialPct / 100.0
float runnerFrac = 1.0 - partialFrac

// ═══════════════════════════════════════════════════════════════════════════
// DETECCIÓN DE ACTIVO (índice vs no-índice)
// ═══════════════════════════════════════════════════════════════════════════
isCrypto = syminfo.type == "crypto"

tickerL = str.lower(syminfo.ticker)
rootL = str.lower(syminfo.root)

isSP = str.contains(tickerL,"spx") or str.contains(tickerL,"sp500") or str.contains(tickerL,"us500") or str.contains(tickerL,"spy") or rootL == "es" or rootL == "gspc"
isNQ = str.contains(tickerL,"ndx") or str.contains(tickerL,"nas100") or str.contains(tickerL,"us100") or str.contains(tickerL,"qqq") or rootL == "nq"
isRTY = str.contains(tickerL,"rut") or str.contains(tickerL,"us2000") or str.contains(tickerL,"iwm") or rootL == "rty"
isJP225 = str.contains(tickerL,"jp225") or str.contains(tickerL,"ni225") or str.contains(tickerL,"nkd") or rootL == "jp225" or rootL == "ni225" or rootL == "nkd"
isDAX = str.contains(tickerL,"dax") or str.contains(tickerL,"fdax") or rootL == "dax" or rootL == "fdax"
isFTSE = str.contains(tickerL,"ftse") or str.contains(tickerL,"uk100") or rootL == "ftse" or rootL == "z"
isSX5E = str.contains(tickerL,"sx5e") or str.contains(tickerL,"stoxx50") or rootL == "sx5e"
isHSI = str.contains(tickerL,"hsi") or str.contains(tickerL,"hangseng") or rootL == "hsi"
isASX = str.contains(tickerL,"asx") or str.contains(tickerL,"aus200") or rootL == "ap"

// El oro NUNCA es un índice
isGold = str.contains(tickerL,"xau") or str.contains(tickerL,"gold") or str.contains(tickerL,"oro") or rootL == "xauusd" or rootL == "gold" or rootL == "xau"

allowed = not isCrypto and not isGold and (isSP or isNQ or isRTY or isJP225 or isDAX or isFTSE or isSX5E or isHSI or isASX)

// ═══════════════════════════════════════════════════════════════════════════
// TEMPORALIDAD + GATE MEW + SESIÓN ACTUAL
// ═══════════════════════════════════════════════════════════════════════════
is1m = timeframe.isintraday and timeframe.multiplier == 1 and not timeframe.isseconds
is5m = timeframe.isintraday and timeframe.multiplier == 5 and not timeframe.isseconds
is15m = timeframe.isintraday and timeframe.multiplier == 15 and not timeframe.isseconds

isSupported = not allowed and (is1m or is5m or is15m)

bool inSessAsia = not na(time(timeframe.period, asiaSessionInput, sessTzInput))
bool inSessLon = not na(time(timeframe.period, lonSessionInput, sessTzInput))
bool inSessNy = not na(time(timeframe.period, nySessionInput, sessTzInput))
int curSessionId = inSessAsia ? 0 : inSessLon ? 1 : inSessNy ? 2 : 3
max_bars_back(curSessionId, 5000)

var int firstBarTime = na
if isSupported and na(firstBarTime)
    firstBarTime := time

// ═══════════════════════════════════════════════════════════════════════════
// MEW · LÓGICA
// ═══════════════════════════════════════════════════════════════════════════
ema1m = ta.ema(close, emaLength1m)
ema5m = ta.ema(close, emaLength5m)
ema15m = ta.ema(close, emaLength15m)
emaValue = is1m ? ema1m : is5m ? ema5m : is15m ? ema15m : na
max_bars_back(emaValue, 5000)

// 15m: 2 días. 1m: 240 min. 5m: 480 min. TFs mayores: sin expiración por tiempo.
int maxChainMs = is15m ? 2 * 24 * 60 * 60000 : is1m ? 240 * 60000 : is5m ? 480 * 60000 : na

bool showEmaBase = showEMA and isSupported
plot(showEmaBase and emaStyleInput == "Línea" ? emaValue : na, title="EMA Mew (Línea)", color=emaColor, linewidth=emaWidth, style=plot.style_line, force_overlay=true)
plot(showEmaBase and emaStyleInput == "Escalonada" ? emaValue : na, title="EMA Mew (Escalonada)", color=emaColor, linewidth=emaWidth, style=plot.style_stepline, force_overlay=true)
plot(showEmaBase and emaStyleInput == "Cruz" ? emaValue : na, title="EMA Mew (Cruz)", color=emaColor, linewidth=emaWidth, style=plot.style_cross, force_overlay=true)
plot(showEmaBase and emaStyleInput == "Círculos" ? emaValue : na, title="EMA Mew (Círculos)", color=emaColor, linewidth=emaWidth, style=plot.style_circles, force_overlay=true)

// ── RSI: universal, visible siempre en cualquier activo y temporalidad
rsiValue = ta.rsi(close, rsiLength)
max_bars_back(rsiValue, 5000)
rsiTintColor = rsiValue >= rsiOB ? rsiObTintColor : rsiValue <= rsiOS ? rsiOsTintColor : rsiColor
rsiPlot = plot(showRSI ? rsiValue : na, title="RSI", color=rsiTintColor, linewidth=rsiWidth)

plot(showRsiLevels ? rsiOB : na, title="RSI OB", color=rsiObColor, linewidth=rsiLevelWidth, style=plot.style_circles)
plot(showRsiLevels ? rsiMid : na, title="RSI MID", color=rsiMidColor, linewidth=rsiLevelWidth, style=plot.style_circles)
plot(showRsiLevels ? rsiOS : na, title="RSI OS", color=rsiOsColor, linewidth=rsiLevelWidth, style=plot.style_circles)

midHidden = plot(rsiMid, color=na, display=display.none)
fill(rsiPlot, midHidden, 100, rsiOB, top_color=showRsiFill ? rsiObFillTop : na, bottom_color=showRsiFill ? rsiObFillBottom : na, title="RSI OB Fill")
fill(rsiPlot, midHidden, rsiOS, 0, top_color=showRsiFill ? rsiOsFillTop : na, bottom_color=showRsiFill ? rsiOsFillBottom : na, title="RSI OS Fill")

lowPeak = ta.pivotlow(rsiValue, lbL, lbR)
highPeak = ta.pivothigh(rsiValue, lbL, lbR)
lowPeakFound = barstate.isconfirmed and not na(lowPeak)
highPeakFound = barstate.isconfirmed and not na(highPeak)

priceLowAtPeak = low[lbR]
priceHighAtPeak = high[lbR]

var float prevLowRsi = na
var float prevLowPrice = na
var int prevLowBar = na
var bool bullTouched50 = false

var float prevHighRsi = na
var float prevHighPrice = na
var int prevHighBar = na
var bool bearTouched50 = false

var float minSincePrevLow = na
var float maxSincePrevHigh = na
max_bars_back(minSincePrevLow, 5000)
max_bars_back(maxSincePrevHigh, 5000)

var int bullChainCount = 0
var bool bullChainHQ = false
var int bullChainLastBar = na
var int bearChainCount = 0
var bool bearChainHQ = false
var int bearChainLastBar = na

var float bullAnchorRsi = na
var float bullAnchorPrice = na
var int bullAnchorTime = na
var int bullEntryPeakCount = 0
var bool bullAnchorTouched50 = false
var bool bullEntryHQ = false

var float bearAnchorRsi = na
var float bearAnchorPrice = na
var int bearEntryPeakCount = 0
var int bearAnchorTime = na
var bool bearAnchorTouched50 = false
var bool bearEntryHQ = false

var int setupDir = 0
var string setupType = ""
var int setupCount = 0
var float setupSL = na
var int setupPeakBar = na

var int orderState = 0
var int tradeDir = 0
var float tradeEntry = na
var float tradeSL = na
var float tradeTP1 = na
var float tradeTP2 = na
var int tradeSignalBar = na
var int tradeFillBar = na
var int tradeSession = 0

var box profitBox = na
var box riskBox = na
var line entryLine = na
var line slLine = na
var line tp1Line = na
var line tp2Line = na
var label entryLabel = na
var label slLabel = na
var label tp1Label = na
var label tp2Label = na
var label resultLabel = na

// Variables para Back-dating (entradas históricas)
var int histEntryBar = na
var float histEntryPrice = na
var float histEntrySL = na
var int histShortEntryBar = na
var float histShortEntryPrice = na
var float histShortEntrySL = na

// Métricas MFE originales
var int winCount = 0
var int loseCount = 0
var int noEntryCount = 0
var int tp2Count = 0
var float grossProfitR = 0.0
var float grossLossR = 0.0

// Métricas por sesión (sincronizadas con WIN/LOSE/NET R MFE)
var array<int> sessWin = array.new_int(4, 0)
var array<int> sessLose = array.new_int(4, 0)
var array<float> sessNetR = array.new_float(4, 0.0)

f_add_session_win(int sId, float rVal) =>
    array.set(sessWin, sId, array.get(sessWin, sId) + 1)
    array.set(sessNetR, sId, array.get(sessNetR, sId) + rVal)

f_add_session_lose(int sId) =>
    array.set(sessLose, sId, array.get(sessLose, sId) + 1)
    array.set(sessNetR, sId, array.get(sessNetR, sId) - 1.0)

// Métricas REAL (parcial % en TP2 + runner hasta divergencia contraria o BE en Entry)
var int realWinCount = 0
var int realBeCount = 0
var int realLoseCount = 0
var float realGrossWinR = 0.0
var float realGrossLossR = 0.0

var array<int> realRunDir = array.new_int()
var array<float> realRunEntry = array.new_float()
var array<float> realRunTarget = array.new_float()
var array<float> realRunStop = array.new_float()
var array<float> realRunRisk = array.new_float()
var array<int> realRunState = array.new_int() // 0 = espera TP2, 1 = parcial cobrado / runner activo
var array<int> realRunStartBar = array.new_int()

// Historial visual: últimas 5 completas; anteriores solo resultado.
const int FULL_DETAIL_TRADES = 5
const int DETAIL_OBJECTS_PER_TRADE = 4
const int BOX_OBJECTS_PER_TRADE = 2
var array<box> recentDetailBoxes = array.new_box()
var array<line> recentDetailLines = array.new_line()
var array<label> recentDetailLabels = array.new_label()
var array<label> recentResultLabels = array.new_label()
var array<int> recentResultCodes = array.new_int()

// Trackers MFE
var array<int> winTrackDir = array.new_int()
var array<float> winTrackEntry = array.new_float()
var array<float> winTrackRisk = array.new_float()
var array<float> winTrackMaxR = array.new_float()
var array<int> winTrackStartBar = array.new_int()
var array<label> winTrackLabel = array.new_label()
var array<int> winTrackSess = array.new_int()

// Trackers TP2 informativo
var array<int> tp2TrackDir = array.new_int()
var array<float> tp2TrackTarget = array.new_float()
var array<float> tp2TrackStop = array.new_float()
var array<int> tp2TrackStartBar = array.new_int()

f_set_trade_result(label resultLbl, int resultCode) =>
    if array.size(recentResultLabels) > 0
        int lastTradeIndex = array.size(recentResultLabels) - 1
        array.set(recentResultLabels, lastTradeIndex, resultLbl)
        array.set(recentResultCodes, lastTradeIndex, resultCode)

f_register_trade_details(box profitBx, box riskBx, line entryLn, line stopLn, line target1Ln, line target2Ln, label entryLbl, label stopLbl, label target1Lbl, label target2Lbl) =>
    array.push(recentDetailBoxes, profitBx)
    array.push(recentDetailBoxes, riskBx)
    array.push(recentDetailLines, entryLn)
    array.push(recentDetailLines, stopLn)
    array.push(recentDetailLines, target1Ln)
    array.push(recentDetailLines, target2Ln)
    array.push(recentDetailLabels, entryLbl)
    array.push(recentDetailLabels, stopLbl)
    array.push(recentDetailLabels, target1Lbl)
    array.push(recentDetailLabels, target2Lbl)
    array.push(recentResultLabels, na)
    array.push(recentResultCodes, 0)

    while array.size(recentDetailBoxes) > FULL_DETAIL_TRADES * BOX_OBJECTS_PER_TRADE
        box oldBox = array.shift(recentDetailBoxes)
        if not na(oldBox)
            box.delete(oldBox)

    while array.size(recentDetailLines) > FULL_DETAIL_TRADES * DETAIL_OBJECTS_PER_TRADE
        line oldLine = array.shift(recentDetailLines)
        if not na(oldLine)
            line.delete(oldLine)

    while array.size(recentDetailLabels) > FULL_DETAIL_TRADES * DETAIL_OBJECTS_PER_TRADE
        label oldLabel = array.shift(recentDetailLabels)
        if not na(oldLabel)
            label.delete(oldLabel)

    while array.size(recentResultLabels) > FULL_DETAIL_TRADES
        label oldResultLabel = array.shift(recentResultLabels)
        int oldResultCode = array.shift(recentResultCodes)

        if not na(oldResultLabel)
            if oldResultCode == -1
                label.set_text(oldResultLabel, "LOSE")
            else if oldResultCode == 2
                label.set_text(oldResultLabel, "NO ENTRY")
    array.size(recentDetailLines)

var table statsTable = table.new(position.top_right, 2, 22)

if barstate.isconfirmed and not na(rsiValue[lbR])
    if not na(prevLowBar)
        minSincePrevLow := math.min(minSincePrevLow, low)
    if not na(prevHighBar)
        maxSincePrevHigh := math.max(maxSincePrevHigh, high)

    if not na(prevLowRsi) and rsiValue[lbR] >= rsiMid
        bullTouched50 := true
    if not na(prevHighRsi) and rsiValue[lbR] <= rsiMid
        bearTouched50 := true

    if isSupported
        if not na(bullAnchorRsi) and rsiValue[lbR] >= rsiMid
            bullAnchorTouched50 := true
        if not na(bearAnchorRsi) and rsiValue[lbR] <= rsiMid
            bearAnchorTouched50 := true

if barstate.isconfirmed and orderState == 0 and not na(setupSL)
    if setupDir == 1
        setupSL := math.min(setupSL, low)
    else if setupDir == -1
        setupSL := math.max(setupSL, high)

bool bullDivNow = false
bool bearDivNow = false

if lowPeakFound
    float currentRsi = rsiValue[lbR]
    float currentPrice = priceLowAtPeak
    int currentBar = bar_index - lbR
    int currentTime = time[lbR]

    if currentRsi <= rsiOS
        bool isLowestInSwing = na(minSincePrevLow[lbR]) or currentPrice <= minSincePrevLow[lbR]
        bool normalBull = not na(prevLowRsi) and prevLowRsi <= rsiOS and currentRsi > prevLowRsi and currentPrice < prevLowPrice and isLowestInSwing
        bool hqBull = normalBull and bullTouched50

        if normalBull
            bullDivNow := true
            bool continuesChain = bullChainCount >= 2 and not na(bullChainLastBar) and bullChainLastBar == prevLowBar
            if continuesChain
                bullChainCount += 1
            else
                bullChainCount := 2
                bullChainHQ := false

            bullChainHQ := bullChainHQ or hqBull
            bullChainLastBar := currentBar
            color divColor = bullChainHQ ? bullHqColor : bullNormalColor

            if showDivLines and not allowed
                line.new(prevLowBar, prevLowRsi, currentBar, currentRsi, xloc=xloc.bar_index, color=divColor, width=bullChainHQ ? divHqWidth : divNormalWidth)
        else
            bullChainCount := 0
            bullChainHQ := false
            bullChainLastBar := na

        if isSupported
            bool sweptBull = not na(prevLowRsi) and currentRsi < prevLowRsi
            bool expiredBull = not na(bullAnchorTime) and not na(maxChainMs) and currentTime - bullAnchorTime >= maxChainMs
            bool restartBull = na(bullAnchorRsi) or sweptBull or expiredBull

            if restartBull
                if orderState == 0 and setupDir == 1
                    setupDir := 0
                    setupType := ""
                    setupCount := 0
                    setupSL := na
                    setupPeakBar := na

                bullAnchorRsi := currentRsi
                bullAnchorPrice := currentPrice
                bullAnchorTime := currentTime
                bullEntryPeakCount := 1
                bullAnchorTouched50 := false
                bullEntryHQ := false
            else
                bullEntryPeakCount += 1
                bool insideWindow = na(maxChainMs) or currentTime - bullAnchorTime < maxChainMs
                bool validBull = bullEntryPeakCount >= 2 and insideWindow and currentRsi > bullAnchorRsi and currentPrice < bullAnchorPrice and isLowestInSwing

                if validBull
                    bullEntryHQ := bullEntryHQ or bullAnchorTouched50
                    if orderState == 0
                        float initSL = low[lbR]
                        for k = 0 to lbR
                            initSL := math.min(initSL, low[k])
                        float prevSL = setupDir == 1 ? setupSL : na
                        setupSL := na(prevSL) ? initSL : math.min(prevSL, initSL)
                        setupDir := 1
                        setupType := bullEntryHQ ? "HQ" : "NORMAL"
                        setupCount := bullEntryPeakCount
                        setupPeakBar := currentBar

                        bearAnchorRsi := na
                        bearAnchorPrice := na
                        bearAnchorTime := na
                        bearEntryPeakCount := 0
                        bearAnchorTouched50 := false
                        bearEntryHQ := false

                        if lbR > 1
                            for i = lbR - 1 to 1 by -1
                                if not na(emaValue[i]) and not na(emaValue[i+1]) and close[i] > emaValue[i] and close[i+1] <= emaValue[i+1]
                                    histEntryBar := bar_index - i
                                    histEntryPrice := emaValue[i]
                                    float sl = low[lbR]
                                    for k = i to lbR
                                        sl := math.min(sl, low[k])
                                    histEntrySL := sl
                                    break

        prevLowRsi := currentRsi
        prevLowPrice := currentPrice
        prevLowBar := currentBar
        minSincePrevLow := currentPrice
        bullTouched50 := false

if highPeakFound
    float currentRsi = rsiValue[lbR]
    float currentPrice = priceHighAtPeak
    int currentBar = bar_index - lbR
    int currentTime = time[lbR]

    if currentRsi >= rsiOB
        bool isHighestInSwing = na(maxSincePrevHigh[lbR]) or currentPrice >= maxSincePrevHigh[lbR]
        bool normalBear = not na(prevHighRsi) and prevHighRsi >= rsiOB and currentRsi < prevHighRsi and currentPrice > prevHighPrice and isHighestInSwing
        bool hqBear = normalBear and bearTouched50

        if normalBear
            bearDivNow := true
            bool continuesChain = bearChainCount >= 2 and not na(bearChainLastBar) and bearChainLastBar == prevHighBar
            if continuesChain
                bearChainCount += 1
            else
                bearChainCount := 2
                bearChainHQ := false

            bearChainHQ := bearChainHQ or hqBear
            bearChainLastBar := currentBar
            color divColor = bearChainHQ ? bearHqColor : bearNormalColor

            if showDivLines and not allowed
                line.new(prevHighBar, prevHighRsi, currentBar, currentRsi, xloc=xloc.bar_index, color=divColor, width=bearChainHQ ? divHqWidth : divNormalWidth)
        else
            bearChainCount := 0
            bearChainHQ := false
            bearChainLastBar := na

        if isSupported
            bool sweptBear = not na(prevHighRsi) and currentRsi > prevHighRsi
            bool expiredBear = not na(bearAnchorTime) and not na(maxChainMs) and currentTime - bearAnchorTime >= maxChainMs
            bool restartBear = na(bearAnchorRsi) or sweptBear or expiredBear

            if restartBear
                if orderState == 0 and setupDir == -1
                    setupDir := 0
                    setupType := ""
                    setupCount := 0
                    setupSL := na
                    setupPeakBar := na

                bearAnchorRsi := currentRsi
                bearAnchorPrice := currentPrice
                bearAnchorTime := currentTime
                bearEntryPeakCount := 1
                bearAnchorTouched50 := false
                bearEntryHQ := false
            else
                bearEntryPeakCount += 1
                bool insideWindow = na(maxChainMs) or currentTime - bearAnchorTime < maxChainMs
                bool validBear = bearEntryPeakCount >= 2 and insideWindow and currentRsi < bearAnchorRsi and currentPrice > bearAnchorPrice and isHighestInSwing

                if validBear
                    bearEntryHQ := bearEntryHQ or bearAnchorTouched50
                    if orderState == 0
                        float initSL = high[lbR]
                        for k = 0 to lbR
                            initSL := math.max(initSL, high[k])
                        float prevSL = setupDir == -1 ? setupSL : na
                        setupSL := na(prevSL) ? initSL : math.max(prevSL, initSL)
                        setupDir := -1
                        setupType := bearEntryHQ ? "HQ" : "NORMAL"
                        setupCount := bearEntryPeakCount
                        setupPeakBar := currentBar

                        bullAnchorRsi := na
                        bullAnchorPrice := na
                        bullAnchorTime := na
                        bullEntryPeakCount := 0
                        bullAnchorTouched50 := false
                        bullEntryHQ := false

                        if lbR > 1
                            for i = lbR - 1 to 1 by -1
                                if not na(emaValue[i]) and not na(emaValue[i+1]) and close[i] < emaValue[i] and close[i+1] >= emaValue[i+1]
                                    histShortEntryBar := bar_index - i
                                    histShortEntryPrice := emaValue[i]
                                    float sl = high[lbR]
                                    for k = i to lbR
                                        sl := math.max(sl, high[k])
                                    histShortEntrySL := sl
                                    break

        prevHighRsi := currentRsi
        prevHighPrice := currentPrice
        prevHighBar := currentBar
        maxSincePrevHigh := currentPrice
        bearTouched50 := false

// ── EJECUCIÓN DE ENTRADAS HISTÓRICAS (BACK-DATING) ──
if orderState == 0 and setupDir == 1 and not na(histEntryBar)
    float risk = histEntryPrice - histEntrySL
    if risk > syminfo.mintick
        int off = bar_index - histEntryBar
        tradeSession := off >= 0 and off <= bar_index ? curSessionId[off] : curSessionId
        resultLabel := na
        tradeDir := 1
        tradeEntry := histEntryPrice
        tradeSL := histEntrySL
        tradeTP1 := tradeEntry + risk * tp1R
        tradeTP2 := tradeEntry + risk * tp2R
        tradeSignalBar := histEntryBar
        tradeFillBar := histEntryBar
        orderState := 2

        int rightBar = bar_index + 1
        int priceLabelBar = priceLabelsOnLeft ? histEntryBar : rightBar
        string countText = setupCount > 2 ? " " + str.tostring(setupCount) + "x" : ""
        string pendingEntryText = "ENTRY " + str.tostring(tradeEntry, format.mintick) + (showSetupInEntryLabel ? "\n" + setupType + countText : "")

        if tradeVisualsEnabled and showTradeBoxes
            profitBox := box.new(histEntryBar, tradeTP2, rightBar, tradeEntry, xloc=xloc.bar_index, border_color=longProfitBorder, bgcolor=longProfitBg, force_overlay=true)
            riskBox := box.new(histEntryBar, tradeEntry, rightBar, tradeSL, xloc=xloc.bar_index, border_color=longRiskBorder, bgcolor=longRiskBg, force_overlay=true)
        else
            profitBox := na
            riskBox := na

        if tradeVisualsEnabled and showTradeLines
            entryLine := line.new(histEntryBar, tradeEntry, rightBar, tradeEntry, xloc=xloc.bar_index, color=entryLineColor, width=entryLineWidth, style=entryLineStyle, force_overlay=true)
            slLine := line.new(histEntryBar, tradeSL, rightBar, tradeSL, xloc=xloc.bar_index, color=slLineColor, width=slLineWidth, style=slLineStyle, force_overlay=true)
            tp1Line := line.new(histEntryBar, tradeTP1, rightBar, tradeTP1, xloc=xloc.bar_index, color=tp1LineColor, width=tp1LineWidth, style=tp1LineStyle, force_overlay=true)
            tp2Line := line.new(histEntryBar, tradeTP2, rightBar, tradeTP2, xloc=xloc.bar_index, color=tp2LineColor, width=tp2LineWidth, style=tp2LineStyle, force_overlay=true)
        else
            entryLine := na
            slLine := na
            tp1Line := na
            tp2Line := na

        entryLabel := tradeVisualsEnabled and showEntryLabel ? label.new(priceLabelBar, tradeEntry, pendingEntryText, xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=entryFilledLabelBg, textcolor=entryLabelText, size=priceLabelSize, force_overlay=true) : na
        slLabel := tradeVisualsEnabled and showSlLabel ? label.new(priceLabelBar, tradeSL, "SL " + str.tostring(tradeSL, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=slLabelBg, textcolor=slLabelText, size=priceLabelSize, force_overlay=true) : na
        tp1Label := tradeVisualsEnabled and showTp1Label ? label.new(priceLabelBar, tradeTP1, "TP1 " + str.tostring(tradeTP1, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=tp1LabelBg, textcolor=tp1LabelText, size=priceLabelSize, force_overlay=true) : na
        tp2Label := tradeVisualsEnabled and showTp2Label ? label.new(priceLabelBar, tradeTP2, "TP2 " + str.tostring(tradeTP2, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=tp2LabelBg, textcolor=tp2LabelText, size=priceLabelSize, force_overlay=true) : na
        f_register_trade_details(profitBox, riskBox, entryLine, slLine, tp1Line, tp2Line, entryLabel, slLabel, tp1Label, tp2Label)

        int barsAfterEntry = bar_index - histEntryBar
        if barsAfterEntry > 1
            for k = barsAfterEntry - 1 to 1 by -1
                if low[k] <= tradeSL
                    int endBar = bar_index - k
                    if not na(profitBox)
                        box.set_right(profitBox, endBar)
                    if not na(riskBox)
                        box.set_right(riskBox, endBar)
                    if not na(entryLine)
                        line.set_x2(entryLine, endBar)
                    if not na(slLine)
                        line.set_x2(slLine, endBar)
                    if not na(tp1Line)
                        line.set_x2(tp1Line, endBar)
                    if not na(tp2Line)
                        line.set_x2(tp2Line, endBar)
                    loseCount += 1
                    grossLossR += 1.0
                    f_add_session_lose(tradeSession)
                    realLoseCount += 1
                    realGrossLossR += 1.0
                    if tradeVisualsEnabled and showLoseLabel
                        resultLabel := label.new(endBar, tradeSL, "LOSE -1R", xloc=xloc.bar_index, yloc=yloc.price, style=label.style_label_left, color=loseLabelBg, textcolor=loseLabelText, size=resultLabelSize, force_overlay=true)
                    f_set_trade_result(resultLabel, -1)
                    orderState := 0
                    tradeDir := 0
                    break

                if high[k] >= tradeTP1
                    int endBar = bar_index - k
                    if not na(profitBox)
                        box.set_right(profitBox, endBar)
                    if not na(riskBox)
                        box.set_right(riskBox, endBar)
                    if not na(entryLine)
                        line.set_x2(entryLine, endBar)
                    if not na(slLine)
                        line.set_x2(slLine, endBar)
                    if not na(tp1Line)
                        line.set_x2(tp1Line, endBar)
                    if not na(tp2Line)
                        line.set_x2(tp2Line, endBar)

                    float bestR = math.max(tp1R, (high[k] - tradeEntry) / risk)
                    bool returnedToEntry = low[k] <= tradeEntry
                    if not returnedToEntry
                        for m = k - 1 to 0 by -1
                            bestR := math.max(bestR, (high[m] - tradeEntry) / risk)
                            if low[m] <= tradeEntry
                                returnedToEntry := true
                                break

                    grossProfitR += bestR
                    winCount += 1
                    f_add_session_win(tradeSession, bestR)
                    if tradeVisualsEnabled and showWinLabel
                        resultLabel := label.new(endBar, tradeTP1, "WIN +" + str.tostring(bestR, "#.##") + "R", xloc=xloc.bar_index, yloc=yloc.price, style=label.style_label_left, color=winLabelBg, textcolor=winLabelText, size=resultLabelSize, force_overlay=true)
                    else
                        resultLabel := na
                    f_set_trade_result(resultLabel, 1)

                    if not returnedToEntry
                        array.push(winTrackDir, 1)
                        array.push(winTrackEntry, tradeEntry)
                        array.push(winTrackRisk, risk)
                        array.push(winTrackMaxR, bestR)
                        array.push(winTrackStartBar, bar_index)
                        array.push(winTrackLabel, resultLabel)
                        array.push(winTrackSess, tradeSession)

                    bool tp2Reached = high[k] >= tradeTP2
                    bool tp2Resolved = tp2Reached
                    if not tp2Reached
                        for m = k - 1 to 0 by -1
                            bool laterSL = low[m] <= tradeSL
                            bool laterTP2 = high[m] >= tradeTP2
                            if laterSL or laterTP2
                                tp2Reached := laterTP2 and not laterSL
                                tp2Resolved := true
                                break
                    if tp2Reached
                        tp2Count += 1
                    else if not tp2Resolved
                        array.push(tp2TrackDir, 1)
                        array.push(tp2TrackTarget, tradeTP2)
                        array.push(tp2TrackStop, tradeSL)
                        array.push(tp2TrackStartBar, bar_index)

                    // Rastreo REAL (parcial en TP2 + runner)
                    int rState = 0
                    if high[k] >= tradeTP2
                        realWinCount += 1
                        realGrossWinR += partialFrac * tp2R
                        rState := (low[k] <= tradeEntry or runnerFrac <= 0.0) ? 2 : 1
                    else if beAfterTp1 and low[k] <= tradeEntry
                        realBeCount += 1
                        rState := 2
                    if rState != 2
                        for m = k - 1 to 0 by -1
                            if rState == 2
                                break
                            if rState == 0
                                float rStopLvl = beAfterTp1 ? tradeEntry : tradeSL
                                bool mHitStop = low[m] <= rStopLvl
                                bool mHitTp2 = high[m] >= tradeTP2
                                if mHitStop
                                    if beAfterTp1
                                        realBeCount += 1
                                    else
                                        realLoseCount += 1
                                        realGrossLossR += 1.0
                                    rState := 2
                                else if mHitTp2
                                    realWinCount += 1
                                    realGrossWinR += partialFrac * tp2R
                                    rState := (low[m] <= tradeEntry or runnerFrac <= 0.0) ? 2 : 1
                            else if rState == 1
                                if low[m] <= tradeEntry
                                    rState := 2
                    if rState != 2
                        array.push(realRunDir, 1)
                        array.push(realRunEntry, tradeEntry)
                        array.push(realRunTarget, tradeTP2)
                        array.push(realRunStop, tradeSL)
                        array.push(realRunRisk, risk)
                        array.push(realRunState, rState)
                        array.push(realRunStartBar, bar_index)

                    orderState := 0
                    tradeDir := 0
                    break

        setupDir := 0
        setupType := ""
        setupCount := 0
        setupSL := na
        setupPeakBar := na
        histEntryBar := na
        histEntryPrice := na
        histEntrySL := na

if orderState == 0 and setupDir == -1 and not na(histShortEntryBar)
    float risk = histShortEntrySL - histShortEntryPrice
    if risk > syminfo.mintick
        int off = bar_index - histShortEntryBar
        tradeSession := off >= 0 and off <= bar_index ? curSessionId[off] : curSessionId
        resultLabel := na
        tradeDir := -1
        tradeEntry := histShortEntryPrice
        tradeSL := histShortEntrySL
        tradeTP1 := tradeEntry - risk * tp1R
        tradeTP2 := tradeEntry - risk * tp2R
        tradeSignalBar := histShortEntryBar
        tradeFillBar := histShortEntryBar
        orderState := 2

        int rightBar = bar_index + 1
        int priceLabelBar = priceLabelsOnLeft ? histShortEntryBar : rightBar
        string countText = setupCount > 2 ? " " + str.tostring(setupCount) + "x" : ""
        string pendingEntryText = "ENTRY " + str.tostring(tradeEntry, format.mintick) + (showSetupInEntryLabel ? "\n" + setupType + countText : "")

        if tradeVisualsEnabled and showTradeBoxes
            profitBox := box.new(histShortEntryBar, tradeEntry, rightBar, tradeTP2, xloc=xloc.bar_index, border_color=shortProfitBorder, bgcolor=shortProfitBg, force_overlay=true)
            riskBox := box.new(histShortEntryBar, tradeSL, rightBar, tradeEntry, xloc=xloc.bar_index, border_color=shortRiskBorder, bgcolor=shortRiskBg, force_overlay=true)
        else
            profitBox := na
            riskBox := na

        if tradeVisualsEnabled and showTradeLines
            entryLine := line.new(histShortEntryBar, tradeEntry, rightBar, tradeEntry, xloc=xloc.bar_index, color=entryLineColor, width=entryLineWidth, style=entryLineStyle, force_overlay=true)
            slLine := line.new(histShortEntryBar, tradeSL, rightBar, tradeSL, xloc=xloc.bar_index, color=slLineColor, width=slLineWidth, style=slLineStyle, force_overlay=true)
            tp1Line := line.new(histShortEntryBar, tradeTP1, rightBar, tradeTP1, xloc=xloc.bar_index, color=tp1LineColor, width=tp1LineWidth, style=tp1LineStyle, force_overlay=true)
            tp2Line := line.new(histShortEntryBar, tradeTP2, rightBar, tradeTP2, xloc=xloc.bar_index, color=tp2LineColor, width=tp2LineWidth, style=tp2LineStyle, force_overlay=true)
        else
            entryLine := na
            slLine := na
            tp1Line := na
            tp2Line := na

        entryLabel := tradeVisualsEnabled and showEntryLabel ? label.new(priceLabelBar, tradeEntry, pendingEntryText, xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=entryFilledLabelBg, textcolor=entryLabelText, size=priceLabelSize, force_overlay=true) : na
        slLabel := tradeVisualsEnabled and showSlLabel ? label.new(priceLabelBar, tradeSL, "SL " + str.tostring(tradeSL, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=slLabelBg, textcolor=slLabelText, size=priceLabelSize, force_overlay=true) : na
        tp1Label := tradeVisualsEnabled and showTp1Label ? label.new(priceLabelBar, tradeTP1, "TP1 " + str.tostring(tradeTP1, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=tp1LabelBg, textcolor=tp1LabelText, size=priceLabelSize, force_overlay=true) : na
        tp2Label := tradeVisualsEnabled and showTp2Label ? label.new(priceLabelBar, tradeTP2, "TP2 " + str.tostring(tradeTP2, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=tp2LabelBg, textcolor=tp2LabelText, size=priceLabelSize, force_overlay=true) : na
        f_register_trade_details(profitBox, riskBox, entryLine, slLine, tp1Line, tp2Line, entryLabel, slLabel, tp1Label, tp2Label)

        int barsAfterEntry = bar_index - histShortEntryBar
        if barsAfterEntry > 1
            for k = barsAfterEntry - 1 to 1 by -1
                if high[k] >= tradeSL
                    int endBar = bar_index - k
                    if not na(profitBox)
                        box.set_right(profitBox, endBar)
                    if not na(riskBox)
                        box.set_right(riskBox, endBar)
                    if not na(entryLine)
                        line.set_x2(entryLine, endBar)
                    if not na(slLine)
                        line.set_x2(slLine, endBar)
                    if not na(tp1Line)
                        line.set_x2(tp1Line, endBar)
                    if not na(tp2Line)
                        line.set_x2(tp2Line, endBar)
                    loseCount += 1
                    grossLossR += 1.0
                    f_add_session_lose(tradeSession)
                    realLoseCount += 1
                    realGrossLossR += 1.0
                    if tradeVisualsEnabled and showLoseLabel
                        resultLabel := label.new(endBar, tradeSL, "LOSE -1R", xloc=xloc.bar_index, yloc=yloc.price, style=label.style_label_left, color=loseLabelBg, textcolor=loseLabelText, size=resultLabelSize, force_overlay=true)
                    f_set_trade_result(resultLabel, -1)
                    orderState := 0
                    tradeDir := 0
                    break

                if low[k] <= tradeTP1
                    int endBar = bar_index - k
                    if not na(profitBox)
                        box.set_right(profitBox, endBar)
                    if not na(riskBox)
                        box.set_right(riskBox, endBar)
                    if not na(entryLine)
                        line.set_x2(entryLine, endBar)
                    if not na(slLine)
                        line.set_x2(slLine, endBar)
                    if not na(tp1Line)
                        line.set_x2(tp1Line, endBar)
                    if not na(tp2Line)
                        line.set_x2(tp2Line, endBar)

                    float bestR = math.max(tp1R, (tradeEntry - low[k]) / risk)
                    bool returnedToEntry = high[k] >= tradeEntry
                    if not returnedToEntry
                        for m = k - 1 to 0 by -1
                            bestR := math.max(bestR, (tradeEntry - low[m]) / risk)
                            if high[m] >= tradeEntry
                                returnedToEntry := true
                                break

                    grossProfitR += bestR
                    winCount += 1
                    f_add_session_win(tradeSession, bestR)
                    if tradeVisualsEnabled and showWinLabel
                        resultLabel := label.new(endBar, tradeTP1, "WIN +" + str.tostring(bestR, "#.##") + "R", xloc=xloc.bar_index, yloc=yloc.price, style=label.style_label_left, color=winLabelBg, textcolor=winLabelText, size=resultLabelSize, force_overlay=true)
                    else
                        resultLabel := na
                    f_set_trade_result(resultLabel, 1)

                    if not returnedToEntry
                        array.push(winTrackDir, -1)
                        array.push(winTrackEntry, tradeEntry)
                        array.push(winTrackRisk, risk)
                        array.push(winTrackMaxR, bestR)
                        array.push(winTrackStartBar, bar_index)
                        array.push(winTrackLabel, resultLabel)
                        array.push(winTrackSess, tradeSession)

                    bool tp2Reached = low[k] <= tradeTP2
                    bool tp2Resolved = tp2Reached
                    if not tp2Reached
                        for m = k - 1 to 0 by -1
                            bool laterSL = high[m] >= tradeSL
                            bool laterTP2 = low[m] <= tradeTP2
                            if laterSL or laterTP2
                                tp2Reached := laterTP2 and not laterSL
                                tp2Resolved := true
                                break
                    if tp2Reached
                        tp2Count += 1
                    else if not tp2Resolved
                        array.push(tp2TrackDir, -1)
                        array.push(tp2TrackTarget, tradeTP2)
                        array.push(tp2TrackStop, tradeSL)
                        array.push(tp2TrackStartBar, bar_index)

                    // Rastreo REAL (parcial en TP2 + runner)
                    int rState = 0
                    if low[k] <= tradeTP2
                        realWinCount += 1
                        realGrossWinR += partialFrac * tp2R
                        rState := (high[k] >= tradeEntry or runnerFrac <= 0.0) ? 2 : 1
                    else if beAfterTp1 and high[k] >= tradeEntry
                        realBeCount += 1
                        rState := 2
                    if rState != 2
                        for m = k - 1 to 0 by -1
                            if rState == 2
                                break
                            if rState == 0
                                float rStopLvl = beAfterTp1 ? tradeEntry : tradeSL
                                bool mHitStop = high[m] >= rStopLvl
                                bool mHitTp2 = low[m] <= tradeTP2
                                if mHitStop
                                    if beAfterTp1
                                        realBeCount += 1
                                    else
                                        realLoseCount += 1
                                        realGrossLossR += 1.0
                                    rState := 2
                                else if mHitTp2
                                    realWinCount += 1
                                    realGrossWinR += partialFrac * tp2R
                                    rState := (high[m] >= tradeEntry or runnerFrac <= 0.0) ? 2 : 1
                            else if rState == 1
                                if high[m] >= tradeEntry
                                    rState := 2
                    if rState != 2
                        array.push(realRunDir, -1)
                        array.push(realRunEntry, tradeEntry)
                        array.push(realRunTarget, tradeTP2)
                        array.push(realRunStop, tradeSL)
                        array.push(realRunRisk, risk)
                        array.push(realRunState, rState)
                        array.push(realRunStartBar, bar_index)

                    orderState := 0
                    tradeDir := 0
                    break

        setupDir := 0
        setupType := ""
        setupCount := 0
        setupSL := na
        setupPeakBar := na
        histShortEntryBar := na
        histShortEntryPrice := na
        histShortEntrySL := na

// ── EJECUCIÓN DE ENTRADAS EN TIEMPO REAL (CRUCES ACTUALES) ──
longCrossRaw = ta.crossover(close, emaValue)
shortCrossRaw = ta.crossunder(close, emaValue)
longCross = isSupported and barstate.isconfirmed and longCrossRaw
shortCross = isSupported and barstate.isconfirmed and shortCrossRaw

if orderState == 0 and setupDir == 1 and not na(setupPeakBar) and not na(setupSL) and bar_index > setupPeakBar and longCross
    float rtSL = setupSL
    float risk = emaValue - rtSL

    if risk > syminfo.mintick
        resultLabel := na
        tradeDir := 1
        tradeEntry := emaValue
        tradeSL := rtSL
        tradeTP1 := tradeEntry + risk * tp1R
        tradeTP2 := tradeEntry + risk * tp2R
        tradeSignalBar := bar_index
        tradeFillBar := na
        orderState := 1

        int rightBar = bar_index + 1
        int priceLabelBar = priceLabelsOnLeft ? bar_index : rightBar
        string countText = setupCount > 2 ? " " + str.tostring(setupCount) + "x" : ""
        string pendingEntryText = "ENTRY " + str.tostring(tradeEntry, format.mintick) + (showSetupInEntryLabel ? "\n" + setupType + countText : "")

        if tradeVisualsEnabled and showTradeBoxes
            profitBox := box.new(bar_index, tradeTP2, rightBar, tradeEntry, xloc=xloc.bar_index, border_color=longProfitBorder, bgcolor=longProfitBg, force_overlay=true)
            riskBox := box.new(bar_index, tradeEntry, rightBar, tradeSL, xloc=xloc.bar_index, border_color=longRiskBorder, bgcolor=longRiskBg, force_overlay=true)
        else
            profitBox := na
            riskBox := na

        if tradeVisualsEnabled and showTradeLines
            entryLine := line.new(bar_index, tradeEntry, rightBar, tradeEntry, xloc=xloc.bar_index, color=entryLineColor, width=entryLineWidth, style=entryLineStyle, force_overlay=true)
            slLine := line.new(bar_index, tradeSL, rightBar, tradeSL, xloc=xloc.bar_index, color=slLineColor, width=slLineWidth, style=slLineStyle, force_overlay=true)
            tp1Line := line.new(bar_index, tradeTP1, rightBar, tradeTP1, xloc=xloc.bar_index, color=tp1LineColor, width=tp1LineWidth, style=tp1LineStyle, force_overlay=true)
            tp2Line := line.new(bar_index, tradeTP2, rightBar, tradeTP2, xloc=xloc.bar_index, color=tp2LineColor, width=tp2LineWidth, style=tp2LineStyle, force_overlay=true)
        else
            entryLine := na
            slLine := na
            tp1Line := na
            tp2Line := na

        entryLabel := tradeVisualsEnabled and showEntryLabel ? label.new(priceLabelBar, tradeEntry, pendingEntryText, xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=entryLabelBg, textcolor=entryLabelText, size=priceLabelSize, force_overlay=true) : na
        slLabel := tradeVisualsEnabled and showSlLabel ? label.new(priceLabelBar, tradeSL, "SL " + str.tostring(tradeSL, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=slLabelBg, textcolor=slLabelText, size=priceLabelSize, force_overlay=true) : na
        tp1Label := tradeVisualsEnabled and showTp1Label ? label.new(priceLabelBar, tradeTP1, "TP1 " + str.tostring(tradeTP1, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=tp1LabelBg, textcolor=tp1LabelText, size=priceLabelSize, force_overlay=true) : na
        tp2Label := tradeVisualsEnabled and showTp2Label ? label.new(priceLabelBar, tradeTP2, "TP2 " + str.tostring(tradeTP2, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=tp2LabelBg, textcolor=tp2LabelText, size=priceLabelSize, force_overlay=true) : na
        f_register_trade_details(profitBox, riskBox, entryLine, slLine, tp1Line, tp2Line, entryLabel, slLabel, tp1Label, tp2Label)

        setupDir := 0
        setupType := ""
        setupCount := 0
        setupSL := na
        setupPeakBar := na

if orderState == 0 and setupDir == -1 and not na(setupPeakBar) and not na(setupSL) and bar_index > setupPeakBar and shortCross
    float rtSL = setupSL
    float risk = rtSL - emaValue

    if risk > syminfo.mintick
        resultLabel := na
        tradeDir := -1
        tradeEntry := emaValue
        tradeSL := rtSL
        tradeTP1 := tradeEntry - risk * tp1R
        tradeTP2 := tradeEntry - risk * tp2R
        tradeSignalBar := bar_index
        tradeFillBar := na
        orderState := 1

        int rightBar = bar_index + 1
        int priceLabelBar = priceLabelsOnLeft ? bar_index : rightBar
        string countText = setupCount > 2 ? " " + str.tostring(setupCount) + "x" : ""
        string pendingEntryText = "ENTRY " + str.tostring(tradeEntry, format.mintick) + (showSetupInEntryLabel ? "\n" + setupType + countText : "")

        if tradeVisualsEnabled and showTradeBoxes
            profitBox := box.new(bar_index, tradeEntry, rightBar, tradeTP2, xloc=xloc.bar_index, border_color=shortProfitBorder, bgcolor=shortProfitBg, force_overlay=true)
            riskBox := box.new(bar_index, tradeSL, rightBar, tradeEntry, xloc=xloc.bar_index, border_color=shortRiskBorder, bgcolor=shortRiskBg, force_overlay=true)
        else
            profitBox := na
            riskBox := na

        if tradeVisualsEnabled and showTradeLines
            entryLine := line.new(bar_index, tradeEntry, rightBar, tradeEntry, xloc=xloc.bar_index, color=entryLineColor, width=entryLineWidth, style=entryLineStyle, force_overlay=true)
            slLine := line.new(bar_index, tradeSL, rightBar, tradeSL, xloc=xloc.bar_index, color=slLineColor, width=slLineWidth, style=slLineStyle, force_overlay=true)
            tp1Line := line.new(bar_index, tradeTP1, rightBar, tradeTP1, xloc=xloc.bar_index, color=tp1LineColor, width=tp1LineWidth, style=tp1LineStyle, force_overlay=true)
            tp2Line := line.new(bar_index, tradeTP2, rightBar, tradeTP2, xloc=xloc.bar_index, color=tp2LineColor, width=tp2LineWidth, style=tp2LineStyle, force_overlay=true)
        else
            entryLine := na
            slLine := na
            tp1Line := na
            tp2Line := na

        entryLabel := tradeVisualsEnabled and showEntryLabel ? label.new(priceLabelBar, tradeEntry, pendingEntryText, xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=entryLabelBg, textcolor=entryLabelText, size=priceLabelSize, force_overlay=true) : na
        slLabel := tradeVisualsEnabled and showSlLabel ? label.new(priceLabelBar, tradeSL, "SL " + str.tostring(tradeSL, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=slLabelBg, textcolor=slLabelText, size=priceLabelSize, force_overlay=true) : na
        tp1Label := tradeVisualsEnabled and showTp1Label ? label.new(priceLabelBar, tradeTP1, "TP1 " + str.tostring(tradeTP1, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=tp1LabelBg, textcolor=tp1LabelText, size=priceLabelSize, force_overlay=true) : na
        tp2Label := tradeVisualsEnabled and showTp2Label ? label.new(priceLabelBar, tradeTP2, "TP2 " + str.tostring(tradeTP2, format.mintick), xloc=xloc.bar_index, yloc=yloc.price, style=priceLabelStyle, color=tp2LabelBg, textcolor=tp2LabelText, size=priceLabelSize, force_overlay=true) : na
        f_register_trade_details(profitBox, riskBox, entryLine, slLine, tp1Line, tp2Line, entryLabel, slLabel, tp1Label, tp2Label)

        setupDir := 0
        setupType := ""
        setupCount := 0
        setupSL := na
        setupPeakBar := na

if orderState != 0
    int rightBar = bar_index + 1
    if not na(profitBox)
        box.set_right(profitBox, rightBar)
    if not na(riskBox)
        box.set_right(riskBox, rightBar)
    if not na(entryLine)
        line.set_x2(entryLine, rightBar)
    if not na(slLine)
        line.set_x2(slLine, rightBar)
    if not na(tp1Line)
        line.set_x2(tp1Line, rightBar)
    if not na(tp2Line)
        line.set_x2(tp2Line, rightBar)
    if not priceLabelsOnLeft
        if not na(entryLabel)
            label.set_x(entryLabel, rightBar)
        if not na(slLabel)
            label.set_x(slLabel, rightBar)
        if not na(tp1Label)
            label.set_x(tp1Label, rightBar)
        if not na(tp2Label)
            label.set_x(tp2Label, rightBar)

// Orden pendiente: si alcanza TP1 antes de Entry → NO ENTRY.
// Si llena y barre SL en la misma vela → LOSE inmediato.
if barstate.isconfirmed and orderState == 1 and bar_index > tradeSignalBar
    bool filled = tradeDir == 1 ? low <= tradeEntry : high >= tradeEntry
    bool reachedTP1 = tradeDir == 1 ? high >= tradeTP1 : low <= tradeTP1

    if filled
        tradeSession := curSessionId
        bool hitSLNow = tradeDir == 1 ? low <= tradeSL : high >= tradeSL
        if not na(entryLabel)
            label.set_text(entryLabel, "ENTRY " + str.tostring(tradeEntry, format.mintick))
            label.set_color(entryLabel, entryFilledLabelBg)
            label.set_textcolor(entryLabel, entryLabelText)

        if hitSLNow
            int endBar = bar_index
            if not na(profitBox)
                box.set_right(profitBox, endBar)
            if not na(riskBox)
                box.set_right(riskBox, endBar)
            if not na(entryLine)
                line.set_x2(entryLine, endBar)
            if not na(slLine)
                line.set_x2(slLine, endBar)
            if not na(tp1Line)
                line.set_x2(tp1Line, endBar)
            if not na(tp2Line)
                line.set_x2(tp2Line, endBar)

            loseCount += 1
            grossLossR += 1.0
            f_add_session_lose(tradeSession)
            realLoseCount += 1
            realGrossLossR += 1.0
            if tradeVisualsEnabled and showLoseLabel
                resultLabel := label.new(endBar, tradeSL, "LOSE -1R", xloc=xloc.bar_index, yloc=yloc.price, style=label.style_label_left, color=loseLabelBg, textcolor=loseLabelText, size=resultLabelSize, force_overlay=true)
            f_set_trade_result(resultLabel, -1)
            orderState := 0
            tradeDir := 0
        else
            orderState := 2
            tradeFillBar := bar_index
    else if reachedTP1
        int endBar = bar_index
        if not na(profitBox)
            box.set_right(profitBox, endBar)
        if not na(riskBox)
            box.set_right(riskBox, endBar)
        if not na(entryLine)
            line.set_x2(entryLine, endBar)
        if not na(slLine)
            line.set_x2(slLine, endBar)
        if not na(tp1Line)
            line.set_x2(tp1Line, endBar)
        if not na(tp2Line)
            line.set_x2(tp2Line, endBar)

        noEntryCount += 1
        if tradeVisualsEnabled and showNoEntryLabel
            resultLabel := label.new(endBar, tradeTP1, "NO ENTRY", xloc=xloc.bar_index, yloc=yloc.price, style=label.style_label_left, color=noEntryLabelBg, textcolor=noEntryLabelText, size=resultLabelSize, force_overlay=true)
        f_set_trade_result(resultLabel, 2)
        orderState := 0
        tradeDir := 0

// Operación ejecutada: SL tiene prioridad si SL y TP1 coinciden.
if barstate.isconfirmed and orderState == 2 and not na(tradeFillBar) and bar_index > tradeFillBar
    bool hitSL = tradeDir == 1 ? low <= tradeSL : high >= tradeSL
    bool hitTP1 = tradeDir == 1 ? high >= tradeTP1 : low <= tradeTP1

    if hitSL
        int endBar = bar_index
        if not na(profitBox)
            box.set_right(profitBox, endBar)
        if not na(riskBox)
            box.set_right(riskBox, endBar)
        if not na(entryLine)
            line.set_x2(entryLine, endBar)
        if not na(slLine)
            line.set_x2(slLine, endBar)
        if not na(tp1Line)
            line.set_x2(tp1Line, endBar)
        if not na(tp2Line)
            line.set_x2(tp2Line, endBar)

        loseCount += 1
        grossLossR += 1.0
        f_add_session_lose(tradeSession)
        realLoseCount += 1
        realGrossLossR += 1.0
        if tradeVisualsEnabled and showLoseLabel
            resultLabel := label.new(endBar, tradeSL, "LOSE -1R", xloc=xloc.bar_index, yloc=yloc.price, style=label.style_label_left, color=loseLabelBg, textcolor=loseLabelText, size=resultLabelSize, force_overlay=true)
        f_set_trade_result(resultLabel, -1)
        orderState := 0
        tradeDir := 0

    else if hitTP1
        int endBar = bar_index
        if not na(profitBox)
            box.set_right(profitBox, endBar)
        if not na(riskBox)
            box.set_right(riskBox, endBar)
        if not na(entryLine)
            line.set_x2(entryLine, endBar)
        if not na(slLine)
            line.set_x2(slLine, endBar)
        if not na(tp1Line)
            line.set_x2(tp1Line, endBar)
        if not na(tp2Line)
            line.set_x2(tp2Line, endBar)

        float riskAbs = math.abs(tradeEntry - tradeSL)
        float currentBestR = tradeDir == 1 ? (high - tradeEntry) / riskAbs : (tradeEntry - low) / riskAbs
        currentBestR := math.max(tp1R, currentBestR)
        bool returnedToEntryNow = tradeDir == 1 ? low <= tradeEntry : high >= tradeEntry

        winCount += 1
        grossProfitR += currentBestR
        f_add_session_win(tradeSession, currentBestR)
        if tradeVisualsEnabled and showWinLabel
            resultLabel := label.new(endBar, tradeTP1, "WIN +" + str.tostring(currentBestR, "#.##") + "R", xloc=xloc.bar_index, yloc=yloc.price, style=label.style_label_left, color=winLabelBg, textcolor=winLabelText, size=resultLabelSize, force_overlay=true)
        else
            resultLabel := na
        f_set_trade_result(resultLabel, 1)

        if not returnedToEntryNow
            array.push(winTrackDir, tradeDir)
            array.push(winTrackEntry, tradeEntry)
            array.push(winTrackRisk, riskAbs)
            array.push(winTrackMaxR, currentBestR)
            array.push(winTrackStartBar, bar_index)
            array.push(winTrackLabel, resultLabel)
            array.push(winTrackSess, tradeSession)

        bool hitTP2Now = tradeDir == 1 ? high >= tradeTP2 : low <= tradeTP2
        if hitTP2Now
            tp2Count += 1
            realWinCount += 1
            realGrossWinR += partialFrac * tp2R
            if not returnedToEntryNow and runnerFrac > 0.0
                array.push(realRunDir, tradeDir)
                array.push(realRunEntry, tradeEntry)
                array.push(realRunTarget, tradeTP2)
                array.push(realRunStop, tradeSL)
                array.push(realRunRisk, riskAbs)
                array.push(realRunState, 1)
                array.push(realRunStartBar, bar_index)
        else
            array.push(tp2TrackDir, tradeDir)
            array.push(tp2TrackTarget, tradeTP2)
            array.push(tp2TrackStop, tradeSL)
            array.push(tp2TrackStartBar, bar_index)
            if beAfterTp1 and returnedToEntryNow
                realBeCount += 1
            else
                array.push(realRunDir, tradeDir)
                array.push(realRunEntry, tradeEntry)
                array.push(realRunTarget, tradeTP2)
                array.push(realRunStop, tradeSL)
                array.push(realRunRisk, riskAbs)
                array.push(realRunState, 0)
                array.push(realRunStartBar, bar_index)

        orderState := 0
        tradeDir := 0

// Actualizar R MFE de cada WIN hasta que el precio vuelva a Entry.
if barstate.isconfirmed
    int winTrackerIndex = array.size(winTrackDir) - 1
    while winTrackerIndex >= 0
        if bar_index > array.get(winTrackStartBar, winTrackerIndex)
            int trackedDir = array.get(winTrackDir, winTrackerIndex)
            float trackedEntry = array.get(winTrackEntry, winTrackerIndex)
            float trackedRisk = array.get(winTrackRisk, winTrackerIndex)
            float previousMaxR = array.get(winTrackMaxR, winTrackerIndex)
            float nextMaxR = trackedDir == 1 ? (high - trackedEntry) / trackedRisk : (trackedEntry - low) / trackedRisk
            nextMaxR := math.max(previousMaxR, nextMaxR)

            if nextMaxR > previousMaxR
                float deltaR = nextMaxR - previousMaxR
                grossProfitR += deltaR
                array.set(winTrackMaxR, winTrackerIndex, nextMaxR)
                int trackedSess = array.get(winTrackSess, winTrackerIndex)
                array.set(sessNetR, trackedSess, array.get(sessNetR, trackedSess) + deltaR)
                label trackedWinLabel = array.get(winTrackLabel, winTrackerIndex)
                if not na(trackedWinLabel)
                    label.set_text(trackedWinLabel, "WIN +" + str.tostring(nextMaxR, "#.##") + "R")

            bool returnedToEntry = trackedDir == 1 ? low <= trackedEntry : high >= trackedEntry
            if returnedToEntry
                array.remove(winTrackDir, winTrackerIndex)
                array.remove(winTrackEntry, winTrackerIndex)
                array.remove(winTrackRisk, winTrackerIndex)
                array.remove(winTrackMaxR, winTrackerIndex)
                array.remove(winTrackStartBar, winTrackerIndex)
                array.remove(winTrackLabel, winTrackerIndex)
                array.remove(winTrackSess, winTrackerIndex)
        winTrackerIndex -= 1

// Actualizar trackers REAL (parcial en TP2 + runner hasta divergencia contraria o BE en Entry).
if barstate.isconfirmed
    int rIdx = array.size(realRunDir) - 1
    while rIdx >= 0
        if bar_index > array.get(realRunStartBar, rIdx)
            int rDir = array.get(realRunDir, rIdx)
            float rEntry = array.get(realRunEntry, rIdx)
            float rTarget = array.get(realRunTarget, rIdx)
            float rStop = array.get(realRunStop, rIdx)
            float rRisk = array.get(realRunRisk, rIdx)
            int rState = array.get(realRunState, rIdx)
            bool removeRunner = false

            if rState == 0
                float stopLvl = beAfterTp1 ? rEntry : rStop
                bool hitStop = rDir == 1 ? low <= stopLvl : high >= stopLvl
                bool hitTp2 = rDir == 1 ? high >= rTarget : low <= rTarget
                if hitStop
                    if beAfterTp1
                        realBeCount += 1
                    else
                        realLoseCount += 1
                        realGrossLossR += 1.0
                    removeRunner := true
                else if hitTp2
                    realWinCount += 1
                    realGrossWinR += partialFrac * tp2R
                    bool hitBeNow = rDir == 1 ? low <= rEntry : high >= rEntry
                    if hitBeNow or runnerFrac <= 0.0
                        removeRunner := true
                    else
                        array.set(realRunState, rIdx, 1)
            else if rState == 1
                bool hitBe = rDir == 1 ? low <= rEntry : high >= rEntry
                bool oppDiv = rDir == 1 ? bearDivNow : bullDivNow
                if hitBe
                    removeRunner := true
                else if oppDiv
                    float runR = math.max(0.0, (rDir == 1 ? close - rEntry : rEntry - close) / rRisk)
                    realGrossWinR += runnerFrac * runR
                    removeRunner := true

            if removeRunner
                array.remove(realRunDir, rIdx)
                array.remove(realRunEntry, rIdx)
                array.remove(realRunTarget, rIdx)
                array.remove(realRunStop, rIdx)
                array.remove(realRunRisk, rIdx)
                array.remove(realRunState, rIdx)
                array.remove(realRunStartBar, rIdx)
        rIdx -= 1

// TP2 informativo: mantiene el SL original y elimina trackers resueltos.
if barstate.isconfirmed
    int trackerIndex = array.size(tp2TrackDir) - 1
    while trackerIndex >= 0
        if bar_index > array.get(tp2TrackStartBar, trackerIndex)
            int trackedDir = array.get(tp2TrackDir, trackerIndex)
            float trackedTarget = array.get(tp2TrackTarget, trackerIndex)
            float trackedStop = array.get(tp2TrackStop, trackerIndex)
            bool trackedHitStop = trackedDir == 1 ? low <= trackedStop : high >= trackedStop
            bool trackedHitTp2 = trackedDir == 1 ? high >= trackedTarget : low <= trackedTarget
            if trackedHitStop or trackedHitTp2
                if not trackedHitStop and trackedHitTp2
                    tp2Count += 1
                array.remove(tp2TrackDir, trackerIndex)
                array.remove(tp2TrackTarget, trackerIndex)
                array.remove(tp2TrackStop, trackerIndex)
                array.remove(tp2TrackStartBar, trackerIndex)
        trackerIndex -= 1

// ═══════════════════════════════════════════════════════════════════════════
// MEW · DASHBOARD DINÁMICO
// ═══════════════════════════════════════════════════════════════════════════
if barstate.islast
    table.set_position(statsTable, dashboardPosition)
    table.set_bgcolor(statsTable, dashboardBg)
    table.set_frame_color(statsTable, dashboardBorderColor)
    table.set_frame_width(statsTable, dashboardBorderWidth)
    table.set_border_color(statsTable, dashboardBorderColor)
    table.set_border_width(statsTable, dashboardBorderWidth)
    table.clear(statsTable, 0, 0, 1, 21)

    if showDashboard and isSupported
        int closedCount = winCount + loseCount
        float realAvgR = realWinCount > 0 ? realGrossWinR / realWinCount : na

        float weeksLoaded = not na(firstBarTime) ? (time - firstBarTime) / 604800000.0 : na
        string tradesWeekText = not na(weeksLoaded) and weeksLoaded >= 0.5 ? str.tostring(closedCount / weeksLoaded, "#.#") + "/sem" : str.tostring(closedCount) + " tot"

        string winRateText = closedCount > 0 ? str.tostring(100.0 * winCount / closedCount, "#.##") + "%" : "—"
        string tp2Text = str.tostring(tp2Count) + (winCount > 0 ? " (" + str.tostring(100.0 * tp2Count / winCount, "#.#") + "%)" : "")

        bool hasMainRows = dashShowWin or dashShowLose or dashShowNoEntry or dashShowTp2 or dashShowWinRate or dashShowRealAvgR or dashShowTradesWeek
        int r = 0

        if hasMainRows
            table.cell(statsTable, 0, r, "RESULTADO", bgcolor=dashboardHeaderBg, text_color=dashboardHeaderText, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, "TOTAL", bgcolor=dashboardHeaderBg, text_color=dashboardHeaderText, text_size=dashboardTextSize)
            r += 1

        if dashShowWin
            table.cell(statsTable, 0, r, "WIN", bgcolor=dashboardBg, text_color=dashboardWinColor, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, str.tostring(winCount), bgcolor=dashboardBg, text_color=dashboardWinColor, text_size=dashboardTextSize)
            r += 1

        if dashShowLose
            table.cell(statsTable, 0, r, "LOSE", bgcolor=dashboardBg, text_color=dashboardLoseColor, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, str.tostring(loseCount), bgcolor=dashboardBg, text_color=dashboardLoseColor, text_size=dashboardTextSize)
            r += 1

        if dashShowNoEntry
            table.cell(statsTable, 0, r, "NO ENTRY", bgcolor=dashboardBg, text_color=dashboardBeColor, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, str.tostring(noEntryCount), bgcolor=dashboardBg, text_color=dashboardBeColor, text_size=dashboardTextSize)
            r += 1

        if dashShowTp2
            table.cell(statsTable, 0, r, "TP2", bgcolor=dashboardBg, text_color=dashboardTp2Color, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, tp2Text, bgcolor=dashboardBg, text_color=dashboardTp2Color, text_size=dashboardTextSize)
            r += 1

        if dashShowWinRate
            table.cell(statsTable, 0, r, "WIN RATE", bgcolor=dashboardBg, text_color=dashboardTextColor, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, winRateText, bgcolor=dashboardBg, text_color=dashboardTextColor, text_size=dashboardTextSize)
            r += 1

        if dashShowRealAvgR
            table.cell(statsTable, 0, r, "R PROM REAL", bgcolor=dashboardBg, text_color=dashboardTextColor, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, na(realAvgR) ? "—" : str.tostring(realAvgR, "#.##") + "R", bgcolor=dashboardBg, text_color=dashboardTextColor, text_size=dashboardTextSize)
            r += 1

        if dashShowTradesWeek
            table.cell(statsTable, 0, r, "TRADES/SEM", bgcolor=dashboardBg, text_color=dashboardAccentColor, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, tradesWeekText, bgcolor=dashboardBg, text_color=dashboardAccentColor, text_size=dashboardTextSize)
            r += 1

        if dashShowSessions
            table.cell(statsTable, 0, r, "SESIÓN", bgcolor=dashboardHeaderBg, text_color=dashboardHeaderText, text_size=dashboardTextSize)
            table.cell(statsTable, 1, r, "W/L · R", bgcolor=dashboardHeaderBg, text_color=dashboardHeaderText, text_size=dashboardTextSize)
            r += 1

            for s = 0 to 3
                int sw = array.get(sessWin, s)
                int sl = array.get(sessLose, s)
                float sr = array.get(sessNetR, s)
                if s < 3 or (sw + sl > 0)
                    string sName = s == 0 ? "ASIA" : s == 1 ? "LONDRES" : s == 2 ? "NY" : "OTROS"
                    color sCol = sr > 0 ? dashboardWinColor : sr < 0 ? dashboardLoseColor : dashboardTextColor
                    table.cell(statsTable, 0, r, sName, bgcolor=dashboardBg, text_color=dashboardTextColor, text_size=dashboardTextSize)
                    table.cell(statsTable, 1, r, str.tostring(sw) + "/" + str.tostring(sl) + " · " + f_fmt_r(sr), bgcolor=dashboardBg, text_color=sCol, text_size=dashboardTextSize)
                    r += 1

// ═══════════════════════════════════════════════════════════════════════════
// ORB EVO · LÓGICA (solo índices, dibujos con force_overlay=true)
// ═══════════════════════════════════════════════════════════════════════════
const int ORB_TIMEOUT_MIN = 120
const int ORB_TIMEOUT_MS = ORB_TIMEOUT_MIN * 60 * 1000
const int EMA200_LEN = 200

float baseMinAmp = 0.25
float baseMaxAmp = 0.90
if isSP
    baseMinAmp := 0.25
    baseMaxAmp := 0.90
else if isNQ
    baseMinAmp := 0.35
    baseMaxAmp := 1.00
else if isRTY
    baseMinAmp := 0.40
    baseMaxAmp := 1.20
else if isDAX
    baseMinAmp := 0.30
    baseMaxAmp := 1.05
else if isFTSE
    baseMinAmp := 0.20
    baseMaxAmp := 0.70
else if isSX5E
    baseMinAmp := 0.30
    baseMaxAmp := 1.00
else if isJP225
    baseMinAmp := 0.35
    baseMaxAmp := 1.15
else if isHSI
    baseMinAmp := 0.35
    baseMaxAmp := 1.10
else if isASX
    baseMinAmp := 0.25
    baseMaxAmp := 0.90

float minAmp = baseMinAmp * ampFactor
float maxAmp = baseMaxAmp * ampFactor

f_autoSession() =>
    int    openH = 9
    int    openM = 30
    string tz    = syminfo.timezone

    if isSP or isNQ or isRTY
        openH := 9
        openM := 30
        tz    := "America/New_York"
    else if isJP225
        openH := 9
        openM := 0
        tz    := "Asia/Tokyo"
    else if isDAX
        openH := 9
        openM := 0
        tz    := "Europe/Berlin"
    else if isFTSE
        openH := 8
        openM := 0
        tz    := "Europe/London"
    else if isSX5E
        openH := 9
        openM := 0
        tz    := "Europe/Berlin"
    else if isHSI
        openH := 9
        openM := 30
        tz    := "Asia/Hong_Kong"
    else if isASX
        openH := 10
        openM := 0
        tz    := "Australia/Sydney"

    int startTotal = openH * 60 + openM - 60
    int endTotal   = openH * 60 + openM + 30

    int sH = math.floor(startTotal / 60)
    int sM = startTotal % 60
    int eH = math.floor(endTotal / 60)
    int eM = endTotal % 60

    [sH, sM, eH, eM, tz]

[sH, sM, eH, eM, tzAuto] = f_autoSession()
int    finalHStart = useAutoSession ? sH : hStart
int    finalMStart = useAutoSession ? sM : mStart
int    finalHEnd   = useAutoSession ? eH : hEnd
int    finalMEnd   = useAutoSession ? eM : mEnd
string finalTz     = useAutoSession ? tzAuto : tzManual

atr = ta.atr(atrLen)
ema200_1h = request.security(syminfo.tickerid, "60", ta.ema(close, EMA200_LEN), lookahead=barmerge.lookahead_off)
plot(allowed and showOrbEma200 ? ema200_1h : na, title="EMA 200 1H", color=orbEma200Color, linewidth=orbEma200Width, force_overlay=true)

sessionStr = f_time(finalHStart, finalMStart) + "-" + f_time(finalHEnd, finalMEnd)
inORB  = not na(time(timeframe.period, sessionStr, finalTz))
newORB = inORB and not inORB[1]
endORB = not inORB and inORB[1]

var float orbHi = na
var float orbLo = na
var int orbStartBar = na
var int orbEndBar = na
var int orbEndTime = na
var box orbBox = na
var label ampLabel = na

var int sessionResult = 0
var bool breakoutRecorded = false
var int breakoutDir = 0
var int breakoutBar = na

if newORB and allowed
    orbHi := high
    orbLo := low
    orbStartBar := bar_index
    orbEndBar := na
    orbEndTime := na
    sessionResult := 0
    breakoutRecorded := false
    breakoutDir := 0
    breakoutBar := na
    if onlyToday
        box.delete(orbBox)
        label.delete(ampLabel)
    orbBox := box.new(bar_index, orbHi, bar_index, orbLo, border_color=neutralBorder,
         border_width=boxWidth, bgcolor=neutralBg, force_overlay=true)

if inORB and allowed and not newORB
    orbHi := math.max(orbHi, high)
    orbLo := math.min(orbLo, low)
    box.set_top(orbBox, orbHi)
    box.set_bottom(orbBox, orbLo)
    box.set_right(orbBox, bar_index)

if endORB and allowed
    orbEndBar := bar_index - 1
    orbEndTime := time
    float amp = orbLo != 0 ? (orbHi-orbLo)/orbLo*100.0 : na
    if not na(amp) and (amp < minAmp or amp > maxAmp)
        ampLabel := label.new(orbEndBar, orbHi,
             amp < minAmp ? "ORB BAJO " + str.tostring(amp,"0.00")+"%" : "ORB ALTO " + str.tostring(amp,"0.00")+"%",
             style=label.style_label_lower_left, color=orbAmpLabelBg, textcolor=orbAmpLabelText, size=size.small, force_overlay=true)

orbReady     = allowed and not inORB and not na(orbEndTime) and not na(orbHi) and not na(orbLo)
elapsedMin   = orbReady ? (time - orbEndTime) / 60000.0 : na
withinWindow = orbReady and elapsedMin >= 0 and elapsedMin <= ORB_TIMEOUT_MIN

validBreakUp = withinWindow and barstate.isconfirmed and not breakoutRecorded and close > orbHi
validBreakDn = withinWindow and barstate.isconfirmed and not breakoutRecorded and close < orbLo

if validBreakUp or validBreakDn
    breakoutRecorded := true
    breakoutDir := validBreakUp ? 1 : -1
    breakoutBar := bar_index
    sessionResult := breakoutDir
    box.set_bgcolor(orbBox, breakoutDir == 1 ? longBg : shortBg)
    box.set_border_color(orbBox, breakoutDir == 1 ? longBorder : shortBorder)

if orbReady and sessionResult == 0 and not breakoutRecorded and elapsedMin > ORB_TIMEOUT_MIN
    sessionResult := 2
    box.set_bgcolor(orbBox, noBreakBg)
    box.set_border_color(orbBox, noBreakBorder)

orbSize = not na(orbHi) and not na(orbLo) ? orbHi-orbLo : na
ampPct  = not na(orbLo) and orbLo != 0 ? (orbHi-orbLo)/orbLo*100.0 : na
rangeValid = not na(ampPct) and ampPct >= minAmp and ampPct <= maxAmp

type PendingTrade
    float hi
    float lo
    float size
    int dir
    int breakoutBar
    int boxStartBar
    int boxEndBar
    bool resolved

var array<PendingTrade> pendingTrades = array.new<PendingTrade>()

if (validBreakUp or validBreakDn) and rangeValid
    PendingTrade newTrade = PendingTrade.new(orbHi, orbLo, orbSize, validBreakUp ? 1 : -1, bar_index, orbStartBar, orbEndBar, false)
    array.push(pendingTrades, newTrade)

if array.size(pendingTrades) > 0
    for i = 0 to array.size(pendingTrades) - 1
        PendingTrade tr = array.get(pendingTrades, i)
        if not tr.resolved and bar_index > tr.breakoutBar
            float target = tr.dir == 1 ? tr.hi + tr.size : tr.lo - tr.size
            float stop   = tr.dir == 1 ? tr.lo : tr.hi
            bool targetTouched = tr.dir == 1 ? high >= target : low <= target
            bool stopTouched   = tr.dir == 1 ? low <= stop : high >= stop
            int result = targetTouched ? 1 : stopTouched ? -1 : 0
            if result != 0
                int labelX = int(math.round((tr.boxStartBar + tr.boxEndBar) / 2.0))
                float labelY = tr.hi + math.max(atr * 0.12, syminfo.mintick * 10)
                label.new(labelX, labelY, result == 1 ? "WIN" : "LOSE", style=label.style_label_down, color=result == 1 ? orbWinColor : orbLoseColor, textcolor=orbTextColor, size=size.small, force_overlay=true)
                tr.resolved := true
                array.set(pendingTrades, i, tr)

if array.size(pendingTrades) > 100
    int j = array.size(pendingTrades) - 1
    while j >= 0 and array.size(pendingTrades) > 80
        PendingTrade oldTrade = array.get(pendingTrades, j)
        if oldTrade.resolved
            array.remove(pendingTrades, j)
        j -= 1

var line extUp05Line = na
var line extUp10Line = na
var line extDn05Line = na
var line extDn10Line = na
var int extExpireTime = na

if endORB and allowed and not na(orbEndTime) and not na(orbHi) and not na(orbLo)
    line.delete(extUp05Line)
    line.delete(extUp10Line)
    line.delete(extDn05Line)
    line.delete(extDn10Line)

    float extSize = orbHi - orbLo
    extExpireTime := orbEndTime + ORB_TIMEOUT_MS

    extUp05Line := line.new(orbEndTime, orbHi + extSize * 0.5, extExpireTime, orbHi + extSize * 0.5, xloc=xloc.bar_time, extend=extend.none, color=orbExtUp05Color, style=line.style_dashed, width=1, force_overlay=true)
    extUp10Line := line.new(orbEndTime, orbHi + extSize,     extExpireTime, orbHi + extSize,     xloc=xloc.bar_time, extend=extend.none, color=orbExtUp10Color, style=line.style_dashed, width=1, force_overlay=true)
    extDn05Line := line.new(orbEndTime, orbLo - extSize * 0.5, extExpireTime, orbLo - extSize * 0.5, xloc=xloc.bar_time, extend=extend.none, color=orbExtDn05Color, style=line.style_dashed, width=1, force_overlay=true)
    extDn10Line := line.new(orbEndTime, orbLo - extSize,     extExpireTime, orbLo - extSize,     xloc=xloc.bar_time, extend=extend.none, color=orbExtDn10Color, style=line.style_dashed, width=1, force_overlay=true)

if not na(extExpireTime) and time >= extExpireTime
    line.delete(extUp05Line)
    line.delete(extUp10Line)
    line.delete(extDn05Line)
    line.delete(extDn10Line)
    extUp05Line := na
    extUp10Line := na
    extDn05Line := na
    extDn10Line := na
    extExpireTime := na

// ═══════════════════════════════════════════════════════════════════════════
// ALERTS
// ═══════════════════════════════════════════════════════════════════════════
alertcondition(validBreakUp, "Mew Evo — ORB LONG breakout", "Mew Evo · ORB: cierre confirmado sobre ORB High.")
alertcondition(validBreakDn, "Mew Evo — ORB SHORT breakout", "Mew Evo · ORB: cierre confirmado bajo ORB Low.")

// Fin.
