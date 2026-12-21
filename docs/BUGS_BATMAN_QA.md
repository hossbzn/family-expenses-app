# Bugs y QA de Batman

Registro de hallazgos reproducibles y comprobaciones pendientes. Para cerrar un hallazgo, anotar el commit de la corrección y el resultado de su prueba.

## Revisión del 24 de noviembre de 2026

- **Rama:** `fix/estabilizacion-senior-v6`.
- **Commit revisado:** `d95255e` (resumen mensual en Inicio y serie «Saldo» en Análisis).
- **Comprobación posterior:** los archivos de los tres hallazgos siguen iguales en `719738d`. Ese commit añade la apertura de movimientos recientes desde Inicio (V6-27) y queda fuera de esta validación.

| ID | Prioridad | Estado | Hallazgo |
|---|---|---|---|
| BATMAN-001 | Alta | Cerrado | El script de Gradle falla en Linux y bloquea la CI. |
| BATMAN-002 | Alta | Cerrado | El detalle de la gráfica «Saldo» puede mostrar operaciones ajenas al cálculo. |
| BATMAN-003 | Media | Cerrado | Inicio puede quedarse en el mes anterior mientras está abierto. |

### BATMAN-001 · Recuperar la CI de Android

El script falla en la línea 82 por un `fi` inesperado. El flujo de GitHub Actions en Ubuntu ejecuta ese script para lanzar las pruebas, lint y la compilación. Referencias en [gradlew](../gradlew) y [ci.yml](../.github/workflows/ci.yml).

- **Reproducción:** ejecutar `bash -n gradlew` desde la raíz del repositorio.
- **Criterio de cierre:** el script pasa la comprobación de sintaxis y las tareas `testDebugUnitTest`, `lintDebug` y `assembleDebug` terminan en GitHub Actions para el commit corregido.

### BATMAN-002 · Hacer que el detalle de «Saldo» cuadre con su gráfica

Análisis calcula «Saldo» como ingresos menos gastos. Al tocar una barra, el detalle se abre con el filtro «Todos», que permite mostrar transferencias, devoluciones y ajustes. Inicio incluye el efecto de las transferencias normales en su cifra mensual, según la especificación. Las dos métricas necesitan etiquetas claras. Referencias en [AnalysisViewModel.kt](../app/src/main/java/com/familyexpenses/app/feature/analysis/AnalysisViewModel.kt) y [V6_SPEC.md](V6_SPEC.md).

- **Reproducción:** registrar un ingreso, un gasto, una transferencia normal y un ajuste en el mismo periodo. Abrir **Análisis → Evolución → Saldo**, pulsar una barra y comparar sus movimientos con el importe mostrado.
- **Criterio de cierre:** el detalle conserva la cuenta y las fechas de la barra y muestra solo los ingresos y gastos que explican su importe. Añadir una prueba de regresión para el filtro y verificar que las etiquetas de Inicio y Análisis identifican la métrica que muestran.

### BATMAN-003 · Actualizar Inicio al cambiar el mes

El mes se calcula al recibir datos de Room. Si la app permanece en Inicio al pasar del último día del mes al primero y los datos no cambian, la tarjeta puede conservar la etiqueta y el importe anteriores. Referencia en [DashboardRepository.kt](../app/src/main/java/com/familyexpenses/app/data/repository/DashboardRepository.kt).

- **Reproducción:** con Inicio visible y datos del mes anterior, simular el cambio de mes sin registrar movimientos.
- **Criterio de cierre:** la etiqueta y la cifra se actualizan juntas para Familia y Personal. Cubrir con un reloj controlable el paso de mes mientras la pantalla está abierta y la vuelta desde segundo plano.

### Verificación y QA visual

- **En `d95255e`:** ejecutando Gradle 9.9.1 directamente, pasaron 127 pruebas unitarias, lint terminó con 0 errores y 4 advertencias y se generó el APK de depuración.
- **Pendiente en Galaxy S25:** comprobar Ingreso y Gasto con tamaño de fuente estándar y ampliado. Verificar que los textos caben, que las acciones fijas se alcanzan cómodamente y que se puede llegar a los tres últimos movimientos con la barra inferior visible.

## Recurrentes · 1 de diciembre de 2026

Revisión de código en `2009df9` a partir del aviso en el Galaxy S25. Se desconoce la versión instalada y si los movimientos observados se generaron en modo automático o pendiente. Los siguientes hallazgos quedan abiertos, pendientes de validación interactiva.

### BATMAN-004 · El aviso de Inicio recibe el toque pero no abre Pendientes

La ruta inicial `home` omite `onRecurringClick` al construir `HomeRoute`. El valor por defecto es una función vacía. Con al menos una ocurrencia pendiente visible se muestra el contador y tocarlo no navega. La ruta `dashboard` sí conecta esa acción, pero la aplicación arranca en `home`. Una ejecución automática, en cambio, ya registrada, no cuenta como pendiente. Véanse [HomeScreen.kt](../app/src/main/java/com/familyexpenses/app/feature/home/HomeScreen.kt) y [FamilyExpensesNavHost.kt](../app/src/main/java/com/familyexpenses/app/navigation/FamilyExpensesNavHost.kt).

**Cierre.** Probar desde el arranque real con un pendiente vencido y notificaciones desactivadas. El aviso debe abrir Pendientes en un toque, mostrar esa ocurrencia y actualizar el contador después de confirmarla. Repetir con cero pendientes y con una ejecución automática. Probar por separado la reaparición de pospuestos documentada en REV-006.

### BATMAN-005 · Editar una regla es difícil de descubrir y el formulario se cierra antes de conocer el resultado

Mis Reglas abre un detalle con «Cerrar» al tocar la tarjeta. El lápiz de la lista carga la regla en un formulario situado arriba, sin desplazar la lista al editor. Guardar oculta el formulario al invocar el guardado asíncrono. La revisión de un pendiente admite cambiar importe y fecha antes de confirmar. La edición de la regla afecta a ejecuciones futuras según la [especificación V6.1](RECURRENTES_V6_1.md). Véase [RecurrenceScreen.kt](../app/src/main/java/com/familyexpenses/app/feature/recurrence/RecurrenceScreen.kt).

**Cierre.** En S25, abrir una regla situada al final de la lista, editarla desde su detalle y ver inmediatamente el formulario precargado. Simular un fallo al guardar y comprobar que el editor conserva los valores y muestra el motivo. Tras guardar correctamente y reentrar, comprobar la nueva configuración, una ejecución futura con los nuevos valores y que el pendiente anterior y el movimiento registrado conservan sus datos.

### BATMAN-006 · Guardar una regla existente puede reactivarla

El formulario de edición construye la entidad con estado ACTIVE y una nueva fecha de creación. El caso de uso recupera la regla previa pero al guardar solo sustituye la próxima ejecución de la entidad recibida. Editar el importe de una regla pausada o archivada puede reactivarla sin usar Reactivar o Restaurar. Véanse [RecurrenceViewModel.kt](../app/src/main/java/com/familyexpenses/app/feature/recurrence/RecurrenceViewModel.kt) y [ManageRecurrenceRulesUseCase.kt](../app/src/main/java/com/familyexpenses/app/domain/usecase/ManageRecurrenceRulesUseCase.kt).

**Cierre.** Probar cambios de importe en reglas activas, pausadas, archivadas y finalizadas. Verificar identidad, fecha de creación y estado tras guardar y volver a abrir. Ejecutar la reconciliación en la prueba y verificar que una regla pausada o archivada sigue sin generar movimientos.

---

### Estado de corrección en código (11 de diciembre de 2026)

- **BATMAN-002 (corregido en código, pendiente QA visual en Galaxy S25):**
  - [ComputeAnalysisUseCase.kt](../app/src/main/java/com/familyexpenses/app/domain/usecase/ComputeAnalysisUseCase.kt) y [AnalysisViewModel.kt](../app/src/main/java/com/familyexpenses/app/feature/analysis/AnalysisViewModel.kt) implementan ahora las transferencias normales (Opción A) en Análisis: cuentan como gasto en origen e ingreso en destino al filtrar por una cuenta concreta (agrupadas bajo `"Transferencias"` en Categorías), y se excluyen con filtro `Todas`. Devoluciones y ajustes siguen excluidos.
  - Añadido `MovementTypeFilter.ANALYSIS_BALANCE` en [FilterMovementsUseCase.kt](../app/src/main/java/com/familyexpenses/app/domain/usecase/FilterMovementsUseCase.kt) y [HistoryScreen.kt](../app/src/main/java/com/familyexpenses/app/feature/history/HistoryScreen.kt) para que el drill-down desde barras de «Saldo» excluya devoluciones y ajustes, cuadrando con la gráfica.

- **BATMAN-005 y BATMAN-006 (corregidos en código, pendiente QA visual en Galaxy S25):**
  - Separada la pantalla de creación/edición en [RecurrenceFormScreen.kt](../app/src/main/java/com/familyexpenses/app/feature/recurrence/RecurrenceFormScreen.kt) y [RecurrenceFormViewModel.kt](../app/src/main/java/com/familyexpenses/app/feature/recurrence/RecurrenceFormViewModel.kt), con ruta dedicada en [FamilyExpensesNavHost.kt](../app/src/main/java/com/familyexpenses/app/navigation/FamilyExpensesNavHost.kt) y cierre exclusivo tras éxito (`savedEvents`).
  - Rediseñada [RecurrenceScreen.kt](../app/src/main/java/com/familyexpenses/app/feature/recurrence/RecurrenceScreen.kt) con paleta V6 (`OffWhiteBackground`, `PetroleumBluePrimary`, tintes semánticos y `MoneyText` con privacidad), hoja de detalle con acceso directo a **Editar** e historial de ejecuciones, y hojas `ModalBottomSheet` para revisión individual, posponer, confirmar todas y restaurar con fecha.
  - Corregido `ManageRecurrenceRulesUseCase.updateRule` para preservar `status` y `createdAt` en todos los estados (`ACTIVE`, `PAUSED`, `ARCHIVED`, `COMPLETED`).
  - Validación automática ejecutada: `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug` en verde (**134 tests pasados, 0 fallos, 0 omitidos**, `lintDebug` sin errores y APK debug generado).

### Cierre definitivo (21 de diciembre de 2026)

- **BATMAN-001:** Confirmado en verde en GitHub Actions (`main`, run `48797286143`). **Cerrado (`DONE`).**
- **BATMAN-002 a BATMAN-006:** Validados por el usuario sobre `main` (`fb67a72`) y cubiertos por la suite actual (**158 tests en 41 suites**, `lintDebug` 0 errores, `assembleDebug` OK). **Cerrados (`DONE`).**

