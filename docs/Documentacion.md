# Manual — Family Expenses V6

**Este documento describe el comportamiento objetivo e implementado en Family Expenses V6.** Para conocer el funcionamiento del MVP previo consulte [archive/MVP_LEGACY.md](archive/MVP_LEGACY.md). Fuente de verdad: [V6_SPEC.md](V6_SPEC.md).

## Sistema visual y diseño
La aplicación aplica un sistema visual limpio en Material Design 3 con fondo neutro blanco roto (`#F8F9FA`), superficies en blanco puro (`#FFFFFF`) y **azul petróleo** (`#1A3644`) como color principal. Se utiliza verde apagado (`#2E7D32`) y rojo apagado (`#C62828`) de forma secundaria y semántica para ingresos y gastos. Todos los componentes interactivos respetan una rejilla base de 8 dp y un tamaño táctil mínimo de 48 dp $\times$ 48 dp. La interfaz está optimizada para pantallas compactas como Galaxy S25 base (360-412 dp), permitiendo scroll vertical y ofreciendo compatibilidad con texto ampliado y alto contraste.

## Inicio
Al abrir verás las dos cuentas: **Familia** y **Personal** con el mismo peso y jerarquía visual. Cada tarjeta muestra el **saldo del mes en curso** (ingresos, gastos imputados a cuenta responsable y transferencias normales del mes, excluyendo devoluciones de adelanto, ajustes y meses anteriores). Pulsando una cuenta abres su detalle para consultar el saldo disponible real acumulado. Debajo, **Adelantos** indica quién debe a quién o «Sin adelantos pendientes» (siempre visible). A continuación, la sección **Últimos movimientos** muestra exactamente los tres movimientos más recientes registrados (gastos, ingresos, transferencias, devoluciones, ajustes y recurrentes) con concepto, fecha, cuenta e importe; al pulsar cualquiera de ellos se abre su detalle para modificarlo o borrarlo igual que desde Movimientos, junto con el enlace «Ver todos» para abrir la lista completa. En la parte inferior, fijados justo encima del menú de navegación para usar cómodamente con una mano, dispones de los botones grandes **Ingreso** (con signo `+` protagonista a la izquierda) y **Gasto** (con signo `−` protagonista a la derecha). En la cabecera superior dispones del botón de **Modo de Privacidad** (icono de ojo) y el botón de **Ajustes** (⚙️). Menú inferior: Inicio / Movimientos / Análisis.

## Modo de Privacidad Global
Pulsando el botón del ojo en la cabecera de Inicio activas o desactivas el modo de privacidad global. Al activarlo, en **Inicio** se reemplazan por `•••• €` los saldos de las tarjetas Familia y Personal y la deuda neta de Adelantos, manteniendo siempre visibles los importes de los 3 **Últimos movimientos**. En el resto de pantallas (Movimientos, detalles, cuentas, Adelantos, Análisis, Recurrentes y diálogos), los importes numéricos visibles se reemplazan por `•••• €`. En la pantalla de Análisis, se ocultan las cifras, escalas y etiquetas monetarias de los gráficos de barras y anillos. Los conceptos, fechas, cuentas, categorías y frecuencias permanecen siempre visibles. Tu preferencia se guarda localmente en el dispositivo y se mantiene tras reiniciar la app. No altera los datos reales de la contabilidad, las exportaciones CSV ni las copias de seguridad JSON, y no se presenta como una función de cifrado o seguridad con PIN.

## Registrar un gasto
1. Pulsa Nuevo gasto, introduce el importe con teclado numérico (coma, C y retroceso).
2. Elige entre las siete categorías favoritas o toca «Más» (permite buscar y crear categorías); se recuerda la última usada.
3. Revisa dos campos independientes: **Pagado desde** (dinero que sale) y **Gasto de** (a quién se imputa); se recuerda la última pareja.
4. Si son distintas, aparecerá aviso de que se crea adelanto automático. No implica dividir el gasto.
5. Por defecto fecha de hoy; si hace falta abre «Añadir detalles» para descripción o nota.
6. Guarda en la misma pantalla; se ofrece Deshacer al volver a Inicio. Con importe 0 no puedes guardar.

## Registrar un ingreso
Selecciona importe, categoría de ingresos (lista ordenada manualmente) y cuenta de destino. Las categorías de ingreso no usan favoritas y recuerdan sus últimas elecciones por separado. Guarda sin crear deuda.

## Ejemplo económico
Si **Personal paga 80 €** de una compra de Familia, los 80 € salen de Personal, Familia conserva su dinero hasta una devolución, el gasto se registra a Familia para análisis y Familia debe 80 € a Personal. Si Familia devuelve 30 €, se transfieren realmente 30 € a Personal y la deuda queda 50 €, sin ingreso ni gasto adicional.

## Consultar movimientos
Desde la cabecera compacta puedes cambiar de **Cuenta** (`Todas`, `Familia` o `Personal`), abrir la **búsqueda** plegable (por concepto, categoría, cuenta o **importe** en euros) y activar o desactivar el **Modo de Privacidad** (icono de ojo). Debajo, la barra única de periodo permite navegar sin avanzar a meses o años futuros y elegir granularidad (**Mes**, **12 m**, **Año** o **Rango personalizado**), seguida de los chips de categoría (agrupados en **Gastos** e **Ingresos**, con las archivadas etiquetadas) y tipo. El listado agrupa filas compactas de dos líneas por día, sin resumen mensual, mostrando el contador y «Limpiar filtros» en la cabecera de la lista. Pulsa un movimiento para editarlo o eliminarlo con recálculo automático; si el Modo de Privacidad está activo, el importe también aparece oculto en el detalle hasta que pulses para mostrarlo. Las devoluciones y transferencias muestran dirección y se listan sin contabilizarse como gastos/ingresos.

## Análisis
Desde la cabecera compacta puedes cambiar de **Cuenta** (`Todas`, `Familia` o `Personal`) y activar o desactivar el **Modo de Privacidad** (icono de ojo). Debajo, navega entre periodos sin avanzar a meses o años futuros y alterna la granularidad (**Mes**, **12 m**, **Año** o **Rango personalizado**). La tarjeta principal muestra el total de **Gastos**, **Ingresos** o **Saldo** con su variación respecto al periodo anterior. Alterna entre **Categorías** (anillo interactivo con paleta diferenciada y ranking agrupado con variación previa; en **Saldo**, flujo comparativo de Ingresos frente a Gastos con tasa de ahorro y desgloses separados) y **Evolución** (media contextual, pico del periodo, barras con eje cero real en **Saldo**, línea discontinua de media e inspección al toque antes de entrar con «Ver movs», ocultando días sin movimientos en la lista mensual). Pulsar una categoría o una fila de periodo abre **Movimientos** filtrado y al volver se conservan tu vista y filtros.

## Detalle de cuenta, transferencias y adelantos
En cada cuenta puedes Transferir, abrir Movimientos o Adelantos, además de ajustar saldo con motivo o configurar saldo inicial, sin lista de recientes. Para transferir eliges obligatoriamente **Transferencia normal** (solo mueve dinero) o **Devolución de adelanto** (mueve dinero y reduce deuda). La devolución propone dirección e importe pendiente pero permite devolver menos. Adelantos muestra el saldo neto en ambas direcciones y un único historial cronológico con filtros Todos / Adelantos / Devoluciones y acceso directo a la devolución.

## Categorías y ajustes
Desde **Ajustes** accedes a Categorías, Cuentas, Movimientos recurrentes, Datos y seguridad y Acerca de. Las categorías de gasto pueden editarse, archivarse y ordenarse manualmente, con hasta siete favoritas y sustitución guiada al intentar añadir la octava. Las de ingresos se ordenan manualmente, sin favoritas. Las archivadas siguen en histórico y análisis. Los nombres e iconos de Familia y Personal pueden personalizarse; V6 no permite añadir una tercera cuenta.

## Copias y seguridad
V6 guarda los datos localmente y funciona 100 % sin conexión. Desde **Ajustes → Datos y seguridad** puedes exportar movimientos/transferencias/ajustes a CSV validado, crear una copia portable JSON completa y restaurarla tras validación integral y confirmación previa con reemplazo atómico. **Guardar una copia fuera del móvil** es necesario para recuperarte de una pérdida del almacenamiento local. Sin nube, inicio de sesión, sincronización ni PIN propio en V6.

## Recurrencias
Las reglas recurrentes mensuales siguen activas bajo **Ajustes → Movimientos recurrentes** y se ejecutan en segundo plano mediante WorkManager respetando `payingAccountId` y `responsibleAccountId` independientes.

## Estado de verificación
Todos los módulos de V6, Recurrentes V6.1, Sistema Visual Global y Modo de Privacidad están en fase de estabilización senior y verificación de pruebas.
