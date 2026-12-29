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
  class ApiJS {
    +api()
  }
}
namespace SpringWeb {
  class ContratoController {
    +crear()
    +disponibilidad()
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
AgendaService --> ContratoServicioRepository : cuenta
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
CupoFranja --> Franja : clave
FormularioRecoleccion ..> Franja : horario normalizado
```

El esquema está en `demo/database/sql/02_schema.sql`. La fecha ocupada es la programada o, si falta, la preferida. El formulario conserva la elección original. El cálculo de ocupación consulta los contratos vigentes para el turno en vez de sumar y restar un contador manual.

## De la acción a la evidencia

| Acción | Operación de la API | Regla comprobable |
| --- | --- | --- |
| Ver horarios | GET /api/contratos/disponibilidad | Siete días, dos turnos por día, sin direcciones ni clientes. |
| Contratar | POST /api/contratos | Valida cliente, servicio, cobertura, consentimiento, peso, datos de factura, plazo y cupo. El servidor calcula el importe. |
| Programar | PATCH /api/contratos/{id}/programacion | Solo administrador. Si el destino está lleno, se mantiene la reserva anterior. |
| Iniciar o cancelar | PATCH /api/contratos/{id}/estado | Inicio dentro del turno y cancelación con motivo. |
| Completar | POST /api/contratos/{id}/cierre | Exige un retiro en proceso y peso positivo. |
| Consultar | GET /api/contratos/documentos | El cliente ve lo propio. El administrador ve el conjunto. |
| Reintentar | POST /api/contratos/{id}/documento/reintento | Reutiliza el mismo documento, sin repetir una recepción aceptada. |
| Descargar | GET /api/contratos/{id}/documento/pdf | Solo documentos aceptados de contratos vigentes y usuarios autorizados. |

## Preguntas que conviene practicar

**¿Por qué verificar cupos dos veces?** La pantalla informa. Al confirmar, el servidor bloquea la fila de la franja dentro de la transacción y vuelve a contar antes de guardar. Dos clientes podrían ver el mismo cupo libre. Esta estrategia serializa las reservas de una misma franja incluso en días distintos, un costo razonable para el prototipo.

**¿Qué pasa si la recepción falla?** Se guardan juntos el contrato, su formulario y un documento pendiente. La emisión se intenta en una transacción posterior. Un rechazo o espera del simulador permite reintentar el mismo folio.

**¿Cómo se demuestra sin adelantar el reloj del equipo?** FlujosReciclajeTests fija la hora del servidor durante cada escenario. Prueba exactamente 24 horas, un minuto menos, un inicio temprano, un horario ya vencido y un inicio válido.

## Qué falta para la presentación

El enunciado general, secciones 2.1.3 a 2.1.5, pide conservar los antecedentes de las entregas 1 y 2, explicar herramientas, diagrama por capas y estructura del código, y sumar introducción, conclusiones, terminología y registro de reuniones. Integren las actas auténticas y las correcciones del grupo. Para el hito 4 ensayen la ejecución de ambos casos y relacionen las acciones con el diseño. Validen con el docente las cifras propuestas, la política de anulación y el desafío definitivo.
