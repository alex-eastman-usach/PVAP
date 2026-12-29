# Vuelta y Letra · PVAP · Grupo 2

Implementación de los casos **Contratación de servicios de reciclaje** y **Gestionar facturación**. La base es `main` en `7bf64b2`. Se mantiene Vue 3, Spring Boot 3.5 y Spring Data JPA sobre PostgreSQL. La rama de JDBC y deudas no forma parte de esta versión.

## Abrir el proyecto

Desde Ubuntu en WSL, instala Git, un **JDK 21**, Node.js 22 o 24 y pnpm. Abre en VS Code la carpeta que contiene `demo`. Usa dos terminales del mismo entorno. La primera descarga de Gradle y pnpm necesita internet.

```bash
git clone https://github.com/alex-eastman-usach/PVAP.git
cd PVAP
code .
```

Al clonar solo se obtiene lo publicado en GitHub. Si recibiste las mejoras en un archivo Git, impórtalo desde la raíz del clon antes de iniciar. Estos comandos suponen que el archivo está al lado de la carpeta PVAP.

```bash
git bundle verify ../PVAP_Grupo2.bundle
git fetch ../PVAP_Grupo2.bundle 'refs/heads/desarrollo/*:refs/heads/desarrollo/*'
git switch desarrollo/grupo2-hito3
git diff --stat 7bf64b2..HEAD
```

Si ya estás en una rama de trabajo con cambios locales, guárdalos o usa otro clon. No necesitas fusionar ni subir a main para ensayar.

## Inicio rápido en memoria

**Terminal 1.** Escribe una contraseña ficticia de 8 a 72 caracteres con letras y números. La entrada queda oculta mientras escribes. El modo de ensayo usa H2 y pierde los cambios al detener el proceso. Elige uno de los modos indicados abajo.

```bash
cd demo/backend
read -rsp 'Clave de ensayo: ' PVAP_DEMO_PASSWORD
echo
export PVAP_DEMO_PASSWORD
export PVAP_SII_MODE=TIMEOUT_ONCE
./gradlew demoLocal
```

**Terminal 2.** Desde la raíz del repositorio, ejecuta lo siguiente.

```bash
cd demo/frontend
pnpm install --frozen-lockfile
pnpm dev
```

Abre [la aplicación local](http://127.0.0.1:5173) o la URL que muestre Vite. El backend escucha en 127.0.0.1, puerto 8080. Detén cada proceso con Ctrl+C.

| Cuenta de prueba | Qué permite comprobar |
| --- | --- |
| cliente@pvap.test | Contratar y revisar sus documentos |
| cliente2@pvap.test | Comprobar que sus contratos están separados |
| admin@pvap.test | Programar, cancelar y revisar facturación de todos los clientes |

En Windows con PowerShell se puede usar `$env:PVAP_DEMO_PASSWORD = Read-Host 'Clave ficticia'`, `$env:PVAP_SII_MODE = 'TIMEOUT_ONCE'` y `.\\gradlew.bat demoLocal` en la primera terminal. Los comandos de la segunda terminal son iguales. No guardes claves en Git.

## PostgreSQL para conservar los datos

Usa una base local de desarrollo. Desde la raíz del proyecto y con PostgreSQL iniciado, el primer script crea el rol si falta y pide su contraseña. Si el rol ya existía, conserva su clave. Los comandos de ejemplo corresponden a Ubuntu con PostgreSQL local.

```bash
sudo -u postgres psql -d postgres -v ON_ERROR_STOP=1 < demo/database/sql/01_setup_db.sql
psql -h 127.0.0.1 -U pvap_dev -d pvap_dev -v ON_ERROR_STOP=1 -f demo/database/sql/02_schema.sql
cd demo/backend
read -rsp 'Clave del rol pvap_dev: ' PVAP_DB_PASSWORD
echo
export PVAP_DB_PASSWORD
read -rsp 'Clave ficticia de los usuarios de prueba: ' PVAP_DEMO_PASSWORD
echo
export PVAP_DEMO_PASSWORD
export PVAP_SII_MODE=TIMEOUT_ONCE
./gradlew bootRun --args='--spring.profiles.active=local'
```

Si el administrador de PostgreSQL no usa `sudo`, ejecuta el script 01 con `psql -U postgres -d postgres -f demo/database/sql/01_setup_db.sql`. Para un servidor distinto ajusta `PVAP_DB_URL` y `PVAP_DB_USER`. El perfil local crea usuarios y servicios faltantes y respeta las contraseñas de cuentas existentes. En una BD existente haz un respaldo antes de aplicar el esquema. El perfil estándar usa `validate` y requiere las tres variables de conexión y la tabla de cupos.

El script 03 es opcional. Solo sirve como muestra sobre una base de ensayo vacía, después del 02 y antes del primer arranque. Trae sus propias cuentas con la clave ficticia indicada al inicio del archivo. No lo uses para actualizar una base que ya tiene información.

## Ensayo de ambos casos

1. Entra como cliente y elige papel. Con 12,5 kg a $120 por kg se esperan $1.500 netos, $285 de IVA y $1.785 de total.
2. Selecciona una comuna cubierta, un horario libre y una frecuencia. Elige factura con RUT de prueba 76.123.456-0, razón social y giro ficticios. Prueba primero 76.123.456-7 para observar el rechazo.
3. Acepta el registro y confirma. En Mis documentos busca el código del contrato. Con TIMEOUT_ONCE, reintenta y descarga el PDF. Confirma que se conservó el folio. ACEPTAR acepta a la primera y REJECT_ONCE simula un rechazo inicial.
4. Haz una segunda solicitud en la misma franja, ahora con boleta. En un tercer intento la franja se verá completa. Se cuentan todos los servicios y clientes juntos.
5. Como administrador confirma la primera reserva. No ocupa dos lugares. Mueve la segunda a una fecha libre o cancélala con motivo. Verifica cómo cambian los cupos y el listado de facturación. Un documento anulado queda fuera del total.
6. Entra con la otra cuenta de cliente. No debe acceder a los documentos de la primera. Para probar el inicio y el cierre sin esperar dos días, ejecuta la prueba de integración con reloj controlado.

## Pruebas

```bash
(cd demo/backend && ./gradlew clean test bootJar)
(cd demo/frontend && pnpm test && pnpm build)
```

El informe de Gradle se genera en `demo/backend/build/reports/tests/test/index.html`. Los casos de integración usan H2 aislada y no necesitan credenciales de PostgreSQL. El modo de ensayo no incluye H2 en el JAR de producción.

## Reglas propuestas para validar con el equipo

- Horarios de Santiago, de 09:00 a 13:00 y de 14:00 a 18:00. La creación y el traslado requieren una fecha posterior a hoy y al menos 24 horas hasta el inicio. Cambia `PVAP_ANTICIPACION_HORAS` antes del arranque para ajustar el plazo. Confirmar una reserva en su fecha original no reinicia el plazo, pero debe hacerse antes de ese día.
- Se inician dos cupos por turno, compartidos por todos los materiales. Para cambiar el límite de la mañana en PostgreSQL, por ejemplo, se puede ejecutar `UPDATE cupos_franja SET capacidad = 3 WHERE franja = 'MANANA';`. TARDE es el otro identificador. No bajes el límite por debajo de reservas ya confirmadas sin revisarlas.
- El contrato reserva al crearse. El inicio solo se permite dentro de su turno. Si ya pasó, el administrador reprograma. Los contratos cancelados liberan el lugar. Los completados consumen el turno que utilizaron. Los textos históricos de franja desconocida se cuentan en ambos turnos por precaución y requieren revisión.
- La frecuencia es una preferencia. Cada contrato registra una sola visita. El cupo representa un retiro y no mide peso máximo por vehículo, viajes entre comunas ni disponibilidad de conductores. El campo de encargado es descriptivo.
- El importe simulado se fija al contratar. Registrar el peso real no cambia el documento. Los documentos cancelados mantienen la respuesta histórica del simulador, se presentan anulados y no se pueden descargar o reintentar. No hay cobros ni comunicación real con el SII.

Consulta [la arquitectura y la trazabilidad](docs/Hito3.md) para explicar el código por capas.

## Avance del hito 4

La rama `desarrollo/grupo2-hito4` parte de la del hito 3. Inicia sesión como administrador y abre **Agenda**. Elige una semana y un día. Puedes comprobar cuántos retiros hay por turno, los kilos estimados, la comuna, el encargado y la ocupación. El detalle usa `GET /api/contratos/agenda?desde=2026-12-29` con la fecha elegida y requiere permiso de administrador.

En **Gestión de retiros**, cambia la fecha de una reserva y vuelve a **Agenda** para verificar que se movió. Cancela otra con un motivo y comprueba que dejó de ocupar un cupo. El botón **Ver en Google Maps** abre una búsqueda externa con la dirección, comuna y país. Para la exposición usa direcciones ficticias. La disponibilidad se procesa localmente incluso sin Maps.

Esta vista se identifica como **En desarrollo**. Pendientes para acordar con el docente y el grupo son capacidad por camión y por peso, feriados, tiempos entre comunas, validación de dirección y una posible integración con API de rutas. [Referencia de Maps URLs](https://developers.google.com/maps/documentation/urls/get-started?hl=es-419).
