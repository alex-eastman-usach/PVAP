# Hito 3 · Cómo explicar la implementación

**Objetivo.** Evitar comprometer más retiros de los disponibles y permitir que un cliente o el administrador identifique el comprobante de cada servicio. El alcance corresponde a los dos casos informados por el grupo. Los identificadores oficiales de su matriz deben cotejarse con la entrega anterior.

## Diagrama de clases por capas

```mermaid
classDiagram
direction TB
namespace Vue {
  class ContratacionView
  class SelectorTurno
  class FacturacionView
  class DocumentoPanel
  class GestionContrato
  class ListadoRetiros
  class AgendaView
  class ApiJS {
    +api()
  }
}
namespace SpringWeb {
  class ContratoController {
    +crear()
    +disponibilidad()
    +agenda()
    +programar()
    +listarDocumentos()
    +reintentar()
    +pdf()
  }
  class ApiDtos
}
namespace Negocio {
  class ContratoService {
    +crear()
    +semana()
    +programar()
    +cambiarEstado()
    +cerrar()
  }
  class AgendaService {
    +consultar()
    +reservar()
    +puedeIniciar()
  }
  class DocumentoService {
    +listar()
    +emitir()
    +descargar()
  }
  class LimitesCarga
  class OfertaService
  class CalculoTarifa
  class CuentasService
  class SimuladorSii
  class DocumentoPdf
}
namespace Persistencia {
  class ContratoServicioRepository
  class CupoFranjaRepository
  class DocumentoTributarioSimuladoRepository
  class ServicioReciclajeRepository
  class UsuarioRepository
}
ContratacionView *-- SelectorTurno
FacturacionView *-- DocumentoPanel
ListadoRetiros *-- GestionContrato : vista administrador
AgendaView ..> ApiJS
ContratacionView ..> ApiJS
SelectorTurno ..> ApiJS
GestionContrato ..> ApiJS
FacturacionView ..> ApiJS
DocumentoPanel ..> ApiJS
ApiJS ..> ContratoController : HTTP JSON y PDF
ContratoController ..> ApiDtos
ContratoController --> ContratoService
ContratoController --> DocumentoService
ContratoService --> AgendaService
ContratoService --> CuentasService
ContratoService --> OfertaService
ContratoService ..> CalculoTarifa
ContratoService --> ContratoServicioRepository
ContratoService --> DocumentoTributarioSimuladoRepository : guarda
AgendaService --> ContratoServicioRepository : consulta ocupacion
AgendaService --> LimitesCarga : turno
OfertaService --> LimitesCarga : material
AgendaService --> CupoFranjaRepository : bloquea
DocumentoService --> ContratoService : autoriza
DocumentoService --> CuentasService
DocumentoService --> DocumentoTributarioSimuladoRepository
DocumentoService --> SimuladorSii
DocumentoService --> DocumentoPdf
OfertaService --> ServicioReciclajeRepository
CuentasService --> UsuarioRepository
```

Vue vive en `demo/frontend/src`. ApiJS representa el módulo `services/api.js`. El catálogo usa OfertaController y la sesión AuthController. SecurityConfig aplica los permisos y CSRF. Los paquetes controller, dto, service, repository y entity están en `demo/backend/src/main/java/com/example/demo`. Los repositorios son interfaces de Spring Data JPA. Hibernate traduce sus consultas a SQL y el controlador JDBC las envía a PostgreSQL.

## Asociaciones persistentes

```mermaid
classDiagram
direction LR
Usuario "1" -- "0..*" ContratoServicio : contrata
CategoriaMaterial "1" -- "0..*" ServicioReciclaje : clasifica
ServicioReciclaje "1" -- "0..*" ContratoServicio : identifica
ContratoServicio "1" *-- "1" FormularioRecoleccion
ContratoServicio "1" -- "1" DocumentoTributarioSimulado
DocumentoTributarioSimulado "1" *-- "0..*" IntentoRecepcion
CupoFranja --> Franja : clave
FormularioRecoleccion ..> Franja : horario normalizado
```

El esquema está en `demo/database/sql/02_schema.sql`. La fecha ocupada es la programada o, si falta, la preferida. El formulario conserva la elección original. El cálculo de ocupación consulta los contratos vigentes para el turno en vez de sumar y restar un contador manual.

El documento conserva el folio, los montos y la última respuesta. Cada nueva respuesta del simulador se guarda en `intentos_documento`, identificada por documento y número de intento. Las filas antiguas pueden carecer de hora o de intentos previos. El historial indica lo conocido.

## Herramientas y construcción

| Herramienta | Para qué se usó | Qué mostrar |
| --- | --- | --- |
| Vue 3, Vue Router y Vite | Formularios, navegación por rol y actualización de pantallas durante el desarrollo | `ContratacionView.vue`, `SelectorTurno.vue` y `FacturacionView.vue` |
| Spring Boot, Java 21 y Spring Security | Recibir solicitudes, autorizar al usuario y aplicar las reglas en el servidor | `SecurityConfig`, `ContratoController` y los servicios |
| Spring Data JPA y PostgreSQL | Guardar transacciones, consultar retiros y proteger la última reserva | `CupoFranjaRepository`, `ContratoServicioRepository` y el esquema SQL |
| PDFBox | Crear el documento simulado a partir de los datos guardados | `DocumentoPdf` y el PDF de una factura aceptada |
| Gradle, JUnit, H2, pnpm y Node.js | Probar los límites, los permisos y los cálculos, y compilar la aplicación | `FlujosReciclajeTests` y `demo/frontend/test` |
| Git | Revisar los cambios del grupo y conservar una rama de trabajo común | Historial de `desarrollo/grupo2-hito3` |

## De la acción a la evidencia

| Acción | Operación de la API | Regla comprobable |
| --- | --- | --- |
| Ver horarios | GET /api/contratos/disponibilidad | Siete días, dos turnos por día, sin direcciones ni clientes. |
| Contratar | POST /api/contratos | Valida cliente, servicio, cobertura, consentimiento, peso, datos de factura, plazo, cupo y kilos disponibles. El servidor calcula el importe. |
| Agenda en desarrollo | GET /api/contratos/agenda | Solo administración. Muestra turnos, direcciones y carga estimada. |
| Programar | PATCH /api/contratos/{id}/programacion | Solo administrador. Si el destino está lleno, se mantiene la reserva anterior. |
| Iniciar o cancelar | PATCH /api/contratos/{id}/estado | Inicio dentro del turno y cancelación con motivo. |
| Completar | POST /api/contratos/{id}/cierre | Exige un retiro en proceso y peso positivo. |
| Consultar | GET /api/contratos/documentos | El cliente ve lo propio. El administrador ve el conjunto. |
| Reintentar | POST /api/contratos/{id}/documento/reintento | Reutiliza el mismo documento, sin repetir una recepción aceptada. |
| Descargar | GET /api/contratos/{id}/documento/pdf | Solo documentos aceptados de contratos vigentes y usuarios autorizados. |

## Cómo comprobar una programación

1. Como cliente, elige un día disponible de otra semana y vuelve a la fecha deseada. Confirma que los turnos se actualicen con cada cambio. Contrata un retiro y guarda el código de seguimiento.
2. Como administrador, abre **Gestión de retiros**, ubica el código y selecciona **Programar retiro**. Conserva la fecha, asigna el encargado y pulsa **Guardar programación**.
3. Comprueba que aparezca **Programado** y el formulario se cierre. El contrato ya ocupaba un cupo. En la agenda debe seguir figurando una sola vez.
4. Abre **Modificar programación**. **Guardar cambios** se habilita al cambiar la fecha, el encargado o la ruta con datos válidos. **Volver sin guardar** descarta el borrador y mantiene el retiro. **Cancelar retiro** es una acción distinta que exige un motivo y deja el documento sin efecto.
5. Cambia la ruta y guarda. El cliente puede verla al actualizar **Mis contratos**. La edición conserva el código de seguimiento y el folio del documento.

## Cómo demostrar los dos casos

1. **Contratación.** En papel, ingresa 50.000 kg. El máximo de ensayo es 500 kg. La pantalla impide confirmar y el servidor rechaza solicitudes sobre el límite. Cambia a 12,5 kg y elige una fecha libre que cumpla el plazo. Revisa el resumen antes de confirmar.
2. **Facturación.** Con la tarifa de prueba de $120 por kg, el neto es $1.500, el IVA simulado es $285 y el total es $1.785. Busca por código de seguimiento, abre el historial y descarga el comprobante aceptado. Para mostrar un reintento usa una base de ensayo con `REJECT_ONCE` y verifica el mismo folio antes y después.
3. **Cancelación.** Cancela solo un retiro generado para la prueba. Debe liberar su cupo y sus kilos. El documento queda anulado, fuera del total aceptado y sin opción de descargar. El resto de los contratos conserva sus datos.
4. **Agenda en desarrollo.** Dos visitas de 12,5 y 35 kg en la tarde ocupan los dos cupos aunque solo sumen 47,5 de 800 kg. Si comparten encargado, aparece un aviso para revisar su recorrido. En otro ejemplo, 500 kg de papel dejan 300 kg para el segundo retiro. Un pedido de 300,01 kg excede la carga incluso con un cupo libre.

## Preguntas que conviene practicar

**¿Por qué verificar cupos dos veces?** La pantalla informa. Al confirmar, el servidor bloquea la fila de la franja dentro de la transacción y vuelve a contar antes de guardar. Dos clientes podrían ver el mismo cupo libre. Esta estrategia serializa las reservas de una misma franja incluso en días distintos, un costo razonable para el prototipo.

**¿Qué pasa si la recepción falla?** Se guardan juntos el contrato, su formulario y un documento pendiente. La emisión se intenta en una transacción posterior. Un rechazo o espera del simulador permite reintentar el mismo folio.

**¿Cómo se demuestra sin adelantar el reloj del equipo?** FlujosReciclajeTests fija la hora del servidor durante cada escenario. Prueba exactamente 24 horas, un minuto menos, un inicio temprano, un horario ya vencido y un inicio válido.

**¿Por qué dos retiros del mismo encargado no se bloquean automáticamente?** La franja dura cuatro horas. Dos visitas podrían hacerse en secuencia. Como todavía faltan distancias, tiempos de atención y vehículos, el administrador revisa la advertencia. El sistema mantiene el límite de cupos y kilos.

**¿Qué pasa si dos personas reservan a la vez?** Se probó una franja vacía de dos cupos y 800 kg con cuatro solicitudes simultáneas de 400,01 kg. Una se guardó. Las otras tres recibieron un conflicto porque quedaban 399,99 kg. Luego una solicitud de ese peso exacto completó el turno.

## Guion breve para el grupo

> En el Hito 3 nos enfocamos en contratar un retiro y gestionar su facturación simulada. Al probar el formulario descubrimos que podíamos pedir casi 50 toneladas en un solo retiro. Por eso ahora validamos la cantidad de visitas y los kilos, incluso si dos clientes están reservando al mismo tiempo. El cliente revisa el monto antes de confirmar y puede seguir su documento por el mismo folio.
>
> Como avance dejamos una agenda semanal en desarrollo. Permite ver la carga y revisar las direcciones en Google Maps. Si un encargado tiene dos retiros en la misma tarde, la agenda avisa. Para la siguiente iteración queremos contrastar los límites con la flota disponible y evaluar los tiempos de viaje entre comunas según el desafío que nos planteen.

## Qué falta para la presentación

El enunciado general, secciones 2.1.3 a 2.1.5, pide conservar los antecedentes de las entregas 1 y 2, explicar herramientas, diagrama por capas y estructura del código, y sumar introducción, conclusiones, terminología y registro de reuniones. Integren las actas auténticas y las correcciones del grupo. Para el hito 4 ensayen la ejecución de ambos casos y relacionen las acciones con el diseño. Validen con el docente las cifras propuestas, la política de anulación y el desafío definitivo.

La exposición del Hito 3 dura 35 minutos según la sección 2.1.3. Una distribución posible reserva 10 minutos para el problema y el diseño previo, 10 para el diagrama y las herramientas, 10 para recorrer los dos casos a alto nivel y 5 para conclusiones y pendientes. La ejecución de la aplicación es el foco de la sección 2.1.4. El avance de agenda sigue sujeto al desafío docente.

En la terminología conviene definir *franja* (turno de retiro), *cupo* (una visita), *carga estimada* (suma de kilos previstos), *folio* (identificador del documento) y *recepción simulada* (respuesta generada localmente). Para cada reunión real registren fecha, participantes, tema, acuerdos y pendientes.
