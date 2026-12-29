# Mejoras potenciales

## Propósito

Este documento recoge observaciones surgidas del uso real de Family Expenses antes de convertirlas en historias comprometidas del backlog.

- Una entrada en este fichero representa una idea pendiente de valorar, no una funcionalidad aprobada.
- Las prioridades son provisionales hasta revisar conjuntamente el impacto, el alcance y las pruebas necesarias.
- Cuando una mejora sea aprobada, se trasladará a `BACKLOG.md` y se dejará aquí la referencia correspondiente.
- Las decisiones técnicas y los hallazgos de revisión continúan registrándose en `AI_REVIEW_LOG.md`.

## Estados

- `IDEA`: observación registrada, todavía sin analizar.
- `EVALUAR`: necesita concretar comportamiento, diseño o impacto técnico.
- `APROBADA`: decisión funcional tomada; preparada para trasladarse al backlog.
- `DESCARTADA`: se decide no implementar, indicando el motivo.
- `MOVIDA_A_BACKLOG`: convertida en una historia formal del backlog.

## Resumen

| ID | Área | Mejora potencial | Prioridad provisional | Estado |
|---|---|---|---|---|
| UX-001 | Accesibilidad visual | Aumentar y unificar el tamaño de la tipografía | Alta | MOVIDA_A_BACKLOG (`V6-22`) |
| UX-002 | Sistema visual | Dar más presencia visual a ingresos y gastos | Media | MOVIDA_A_BACKLOG (`V6-22`) |
| UX-003 | Acceso rápido | Añadir un widget o acceso de gasto rápido | Media | MOVIDA_A_BACKLOG (`V6-26`) |
| UX-004 | Recurrentes | Permitir crear recurrencias desde Nuevo gasto y Nuevo ingreso | Alta | MOVIDA_A_BACKLOG (`V6-25`) |
| UX-005 | Recurrentes | Separar la lista de reglas del formulario de creación y edición | Alta | MOVIDA_A_BACKLOG (`V6-24`) |
| UX-006 | Recurrentes | Reducir el desplazamiento vertical y simplificar la navegación | Alta | MOVIDA_A_BACKLOG (`V6-24`) |
| UX-007 | Captura inteligente | Fotografiar un ticket, extraer sus datos y sugerir la categoría | Alta | EVALUAR |
| UX-008 | Copias de seguridad | Guardar y restaurar copias mediante Google Drive | Alta | EVALUAR |
| UX-009 | Inicio | Mostrar el resumen del mes actual como información principal | Alta | MOVIDA_A_BACKLOG (`V6-23`) |
| UX-010 | Entrada de importes | Permitir sumas y restas en el teclado de importe | Alta | MOVIDA_A_BACKLOG (`V6-18`) |
| UX-011 | Registro de movimientos | Rediseñar y unificar Nuevo gasto y Nuevo ingreso para pantallas compactas | Alta | MOVIDA_A_BACKLOG (`V6-18`) |
| UX-012 | Inicio | Evitar scroll/estiramiento innecesario en la pantalla de bienvenida cuando todo cabe en pantalla | Alta | IMPLEMENTADA (REVIEW) |
| UX-013 | Registro de movimientos | Anclar el teclado numérico encima de «Guardar» eliminando el hueco vacío inferior en Nuevo gasto e Ingreso | Alta | IMPLEMENTADA (REVIEW) |
| UX-014 | Pagos detectados | Recordar la configuración del último pago detectado y mostrar más contexto en las tarjetas para validar rápido | Alta | MOVIDA_A_BACKLOG (`V6-29`) |

## Observaciones registradas

### UX-001 — Aumentar y unificar el tamaño de la tipografía

- **Fecha:** 2026-11-23
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-22`.
- **Observación:** El texto, especialmente el de los botones, se percibe pequeño frente a otras aplicaciones utilizadas en el mismo dispositivo.
- **Posible dirección:** Definir una escala tipográfica común y aumentar el texto de acciones principales y secundarias sin perder adaptabilidad en pantallas compactas.
- **Validación futura:** Comprobar todas las pantallas en un Galaxy S25 o anchos de 360–412 dp, incluyendo escalas de fuente del sistema del 100 %, 115 % y 130 %.

### UX-002 — Dar más presencia visual a ingresos y gastos

- **Fecha:** 2026-11-23
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-22`.
- **Observación:** Los colores semánticos actuales resultan poco llamativos y cuesta distinguir visualmente ingresos y gastos con rapidez.
- **Posible dirección:** Revisar verde, rojo, iconos y signos `+`/`−`, manteniendo contraste accesible y sin depender únicamente del color.
- **Decisión pendiente:** Elegir tonos definitivos después de probarlos en el dispositivo real y en las pantallas principales.

### UX-003 — Widget o acceso de gasto rápido

- **Fecha:** 2026-11-23
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-26` (App Shortcuts para Nuevo gasto y Nuevo ingreso).
- **Observación:** Registrar un gasto frecuente debería requerir menos pasos y no obligar a navegar desde la pantalla de Inicio.
- **Posible dirección:** Widget compacto o acceso directo que abra una interfaz mínima para introducir importe, categoría y cuentas recordadas.
- **Cautela:** Evitar registrar importes con un único toque sin confirmación, para reducir altas accidentales.

### UX-004 — Crear recurrencias desde Nuevo gasto y Nuevo ingreso

- **Fecha:** 2026-11-23
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-25`.
- **Observación:** Recurrentes está demasiado escondido dentro de Ajustes y no aparece en el momento natural de crear un movimiento.
- **Posible dirección:** Mantener el acceso de gestión general y añadir una acción como «Hacer recurrente» en Nuevo gasto y Nuevo ingreso, reutilizando los datos ya introducidos.
- **Decisión pendiente:** Determinar si la acción será un interruptor, un botón secundario o un paso posterior opcional.

### UX-005 — Separar la lista del formulario de recurrentes

- **Fecha:** 2026-11-23
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-24`.
- **Observación:** Al dar de alta una recurrencia, el formulario aparece arriba y la lista permanece debajo dentro de la misma pantalla, lo que dificulta entender la jerarquía.
- **Posible dirección:** Una pantalla para listar y gestionar reglas, y otra pantalla o diálogo dedicado para crear y editar una recurrencia.
- **Objetivo:** Que al terminar o cancelar la edición se vuelva a la lista en la posición y pestaña anteriores.

### UX-006 — Reducir el desplazamiento vertical en Recurrentes

- **Fecha:** 2026-11-23
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-24`.
- **Observación:** La pantalla actual es demasiado larga y exige mucho desplazamiento vertical.
- **Posible dirección:** Agrupar opciones, mostrar detalles avanzados solo cuando sean necesarios y separar responsabilidades entre lista, formulario, detalle y pendientes.
- **Validación futura:** Probar creación, edición y revisión de pendientes en un dispositivo compacto sin controles ocultos ni desplazamientos innecesarios.

### UX-007 — Fotografiar un ticket y crear un gasto categorizado

- **Fecha:** 2026-11-23
- **Estado:** `EVALUAR` — aplazada para una fase posterior tras la revisión del 2026-11-24.
- **Observación:** Introducir manualmente los datos de cada ticket reduce mucho la utilidad práctica de la aplicación. Se considera una candidata prioritaria para la siguiente fase.
- **Experiencia deseada:** Desde Nuevo gasto o un acceso directo, fotografiar un ticket —o elegir una imagen existente— y obtener una propuesta editable con comercio, fecha, importe total, concepto y categoría.
- **Flujo propuesto:** Capturar y recortar la imagen; reconocer el texto; detectar comercio, fecha y total; sugerir una categoría; mostrar una revisión obligatoria; completar cuenta pagadora y responsable; guardar mediante el mismo flujo contable de un gasto manual.
- **Primera opción técnica a evaluar:** OCR local en el dispositivo, por ejemplo con Google ML Kit, para evitar depender de conexión, coste por uso o claves externas. La categoría podría sugerirse inicialmente mediante el comercio reconocido, reglas locales y correcciones anteriores del usuario.
- **Opción avanzada a evaluar:** Utilizar Google Cloud Vision o Gemini si el reconocimiento y la categorización local no ofrecen suficiente calidad. Una clave privada no debe incluirse directamente en el APK; requeriría un intermediario seguro o una estrategia explícita de clave aportada por el usuario.
- **Privacidad:** Informar claramente antes de enviar un ticket a un servicio externo. Decidir si la fotografía se elimina tras procesarla o se conserva vinculada al movimiento. Los tickets pueden contener datos personales y de pago.
- **Cautela contable:** Nunca guardar automáticamente sin confirmación. El usuario debe poder corregir importe, fecha, categoría y cuentas antes de registrar el gasto.
- **Validación futura:** Probar tickets con diferentes comercios, iluminación, inclinación, idiomas, múltiples importes, descuentos y totales ambiguos; medir aciertos en comercio, fecha, total y categoría sugerida.

### UX-008 — Copias de seguridad mediante Google Drive

- **Fecha:** 2026-11-23
- **Estado:** `EVALUAR` — aplazada para una fase posterior tras la revisión del 2026-11-24.
- **Observación:** La información financiera debería poder recuperarse al cambiar, perder o restablecer el móvil. El objetivo es almacenar copias de seguridad en Google Drive, no sincronizar movimientos en tiempo real entre dispositivos.
- **Experiencia deseada:** Automatizar en Google Drive la copia portable que ya existe, conservar varias versiones, mostrar la fecha y resultado de la última copia y ofrecer las acciones «Crear copia ahora» y «Restaurar copia».
- **Alcance explícito:** Cada copia será una instantánea completa y recuperable. No se mezclarán automáticamente movimientos procedentes de varios móviles ni se implementará sincronización bidireccional.
- **Autenticación:** Utilizar la cuenta de Google elegida por el usuario mediante OAuth. No incluir tokens, secretos ni credenciales de servicio dentro del APK.
- **Ubicación a evaluar:** Carpeta privada `appDataFolder` de Google Drive para copias gestionadas por la aplicación, o una carpeta visible si se prioriza que el usuario pueda descargar y administrar los archivos manualmente.
- **Seguridad y privacidad:** Valorar cifrado local antes de subir la copia, explicar qué datos se almacenan y permitir desconectar la cuenta y eliminar las copias remotas.
- **Restauración segura:** Antes de sustituir los datos locales, mostrar la fecha y versión de la copia, advertir del reemplazo y crear, cuando sea posible, una copia local de seguridad previa.
- **Funcionamiento:** Los errores de subida o restauración deben ser recuperables y nunca impedir el uso local de la aplicación.
- **Validación futura:** Probar pérdida de conexión, interrupción durante la subida, copias corruptas, varias versiones disponibles, restauración en una instalación limpia y compatibilidad entre diferentes versiones del esquema Room.

### UX-009 — Mostrar el resumen mensual en Inicio

- **Fecha:** 2026-11-24
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-23` (saldo del mes actual como único dato en Inicio incluyendo transferencias normales del mes, saldo disponible en Detalle de cuenta y navegación actual).
- **Observación:** En el uso diario resulta más útil saber cómo va el mes actual que ver como cifra principal el saldo real acumulado desde el inicio. Para consultar otros periodos ya existe la pantalla de Análisis.
- **Experiencia deseada:** Mostrar claramente el mes en curso en Inicio y utilizarlo como resumen inmediato de Familia y Personal, sin obligar a seleccionar filtros.
- **Saldo real:** No eliminar el saldo de caja acumulado, porque representa el dinero disponible y cumple otra función. Puede mostrarse como dato secundario o quedar accesible desde el detalle de cada cuenta.
- **Terminología:** Evitar llamar «saldo» a dos conceptos diferentes. Usar «Saldo disponible» para la caja acumulada y «Resultado de noviembre» o «Gasto de noviembre» para la métrica mensual elegida.
- **Decisión pendiente:** Confirmar si la cifra principal debe ser el gasto total del mes o el resultado neto mensual (`ingresos − gastos`).
- **Criterio contable a evaluar:** Si el objetivo es analizar el mes, los gastos deberían atribuirse a la cuenta responsable, no necesariamente a la pagadora; transferencias, devoluciones y ajustes quedarían fuera del resultado de gasto/ingreso.
- **Navegación:** La acción sobre el resumen mensual puede abrir Análisis ya filtrado al mes y cuenta correspondientes. Los periodos anteriores, anuales o personalizados seguirían consultándose allí.
- **Privacidad y validación:** Respetar la máscara global de importes y probar cambio de mes, meses sin movimientos, importes negativos, cuentas con adelantos y anchuras de 360–412 dp.

### UX-010 — Operaciones en el campo de importe

- **Fecha:** 2026-11-24
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-18`.
- **Observación:** Al introducir un gasto o ingreso puede ser necesario sumar varias cantidades de un ticket. Hacer el cálculo fuera de la aplicación interrumpe el flujo de registro.
- **Experiencia deseada:** Permitir expresiones sencillas como `12,50 + 3,20` y mostrar inmediatamente el resultado `15,70 €` antes de guardar.
- **Primera versión:** Incorporar suma y resta al teclado propio de Nuevo gasto y Nuevo ingreso. Multiplicación, división y paréntesis quedarían fuera hasta comprobar que sean necesarios.
- **Interacción:** Mantener visibles tanto la expresión como el resultado, admitir coma decimal, retroceso y limpieza completa, y desactivar Guardar mientras la expresión esté incompleta o sea inválida.
- **Exactitud contable:** Evaluar la expresión con aritmética decimal exacta o directamente en céntimos. No usar `Float` ni `Double`; en Room se almacenará únicamente el resultado final como `Long` en céntimos.
- **Reglas:** Rechazar resultados negativos, cero, importes con más de dos decimales y desbordamientos. Definir claramente cómo se interpreta el signo menos para no confundir una resta con un importe negativo.
- **Privacidad:** Cuando el modo de privacidad esté activo, ocultar tanto el resultado como los operandos monetarios sin impedir la edición mediante el teclado.
- **Validación futura:** Probar cadenas de operaciones, decimales con coma y punto, correcciones intermedias, expresiones incompletas, importes grandes y el mismo comportamiento en gasto e ingreso.

### UX-011 — Rediseño compacto y unificado de Nuevo gasto y Nuevo ingreso

- **Fecha:** 2026-11-24
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-18` junto con `UX-010`.
- **Observación:** En Nuevo gasto es necesario hacer scroll vertical para alcanzar controles esenciales del teclado, como la coma y el retroceso, y para acceder a Detalles. La misma reorganización debe aplicarse a Nuevo ingreso para conservar una experiencia coherente.
- **Experiencia deseada:** Importe, selección esencial, teclado completo y Guardar visibles simultáneamente en un Galaxy S25 con tamaño de fuente estándar, sin desplazamiento vertical durante el registro habitual.
- **Estructura compartida:** Reutilizar los mismos componentes de importe, teclado, contenedor, espaciado, privacidad y acción de guardado. Gasto mantiene Pagadora/Responsable y favoritas; Ingreso mantiene Destinataria y categorías de ingreso.
- **Detalles:** Abrir fecha y campos opcionales en un panel inferior, conservando el estado al abrirlo y cerrarlo. El formulario principal no debe volver a crecer al incorporar futuras funciones.
- **Accesibilidad:** Guardar debe permanecer accesible. Con texto ampliado se permitirá scroll antes que recortar etiquetas, ocultar controles o reducir las áreas táctiles.
- **Alcance:** El escaneo de tickets (`UX-007`) y el acceso a recurrentes (`UX-004`) continúan como mejoras separadas; deberán integrarse posteriormente sin romper la estructura compacta.
- **Backlog:** Los criterios de aceptación y pruebas quedan definidos en `V6-18` de `BACKLOG.md`.

### UX-012 — Evitar scroll innecesario en la pantalla de Inicio

- **Fecha:** 2026-12-21
- **Área:** Inicio (`HomeScreen.kt`)
- **Contexto:** Uso real en Galaxy S25 (modo oscuro, sin banners adicionales activos).
- **Observación:** Todo el contenido (tarjetas Familia/Personal, Adelantos y Últimos 3 movimientos) cabe holgadamente en pantalla, pero el contenedor `verticalScroll` provoca un scroll/estiramiento innecesario que agrupa los bloques al tocar o deslizar.
- **Comportamiento deseado:** En vista estándar donde todo cabe en pantalla, desactivar el scroll/overscroll (`enabled = scrollState.maxValue > 0` y ajuste fino de espaciados) para que la pantalla se sienta fija y sólida; conservar scroll únicamente cuando el contenido realmente desborde (p. ej. con banners de pendientes/pagos detectados o fuente ampliada).
- **Frecuencia:** Siempre.
- **Estado:** `IMPLEMENTADA (REVIEW)` — implementado en `HomeScreen.kt` (`verticalScroll(..., enabled = scrollState.maxValue > 0)`, espaciados ajustados y sin `Spacer` sobrante).

### UX-013 — Anclar el teclado numérico encima del botón Guardar en Nuevo gasto y Nuevo ingreso

- **Fecha:** 2026-12-21
- **Área:** Registro de movimientos (`CompactTransactionForm.kt`)
- **Contexto:** Uso real en Galaxy S25 en Nuevo gasto (aplica igual a Nuevo ingreso).
- **Observación:** El teclado numérico queda demasiado arriba, dejando un espacio vacío de unos 2 dedos entre la última fila del teclado (`C`, `0`, `,`) y la barra inferior con el botón «Guardar gasto».
- **Comportamiento deseado:** Anclar el teclado numérico en la parte inferior, justo encima del botón «Guardar» (aprovechando el espacio libre superior/intermedio para que el teclado quede a altura cómoda del pulgar), manteniendo desplazamiento accesible si se amplía la fuente del sistema.
- **Frecuencia:** Siempre.
- **Estado:** `IMPLEMENTADA (REVIEW)` — implementado en `CompactTransactionForm.kt` (`BoxWithConstraints` + `heightIn(min = minContentHeight)` + `Arrangement.SpaceBetween`) junto con la cuadrícula 2×4 de favoritas en `AddExpenseScreen.kt`.

### UX-014 — Recordar último pago detectado y enriquecer tarjetas de notificaciones

- **Fecha:** 2026-12-28
- **Área:** Pagos detectados (`DetectedPaymentsViewModel.kt`, `DetectedPaymentsScreen.kt`)
- **Contexto:** Uso real en Galaxy S25 con 2–3 notificaciones pendientes habitualmente.
- **Observación:** Las tarjetas solo mostraban `"Cuenta · Categoría"`, ocultaban `rawPreview` hasta abrir «Revisar», no distinguían «Pagado desde» de «Gasto de» ni recordaban la última configuración confirmada en pagos detectados.
- **Comportamiento deseado:** Recordar última pagadora/responsable/categoría confirmadas en pagos detectados (priorizando el historial real de cada comercio no genérico), mostrar `rawPreview` (oculto en privacidad), origen de la sugerencia, cuentas separadas con aviso de adelanto y edición rápida inline en la tarjeta.
- **Frecuencia:** Frecuente.
- **Estado:** `MOVIDA_A_BACKLOG` — incorporada a `V6-29`.

## Plantilla para nuevas observaciones

```markdown
### UX-XXX — Título breve

- **Fecha:** AAAA-MM-DD
- **Área:**
- **Contexto:** Qué se estaba intentando hacer y desde qué pantalla.
- **Observación:** Qué resultó confuso, lento, pequeño o incómodo.
- **Comportamiento deseado:** Cómo debería sentirse o funcionar.
- **Frecuencia:** Ocasional / frecuente / siempre.
- **Estado:** IDEA
```

## Próxima revisión

Revisar conjuntamente las observaciones después de varios días de uso real, agrupar las relacionadas, decidir prioridades y trasladar únicamente las mejoras aprobadas al backlog formal.
