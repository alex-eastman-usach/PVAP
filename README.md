# Vuelta y Letra · PVAP · Grupo 2

El **Hito 3** cubre **Contratación de servicios de reciclaje** y **Gestionar facturación**. El proyecto usa Vue 3, Spring Boot 3.5, Spring Data JPA y PostgreSQL. La agenda semanal queda como avance en desarrollo dentro de `desarrollo/grupo2-hito3`.

Consulta [la guía del Hito 3](docs/Hito3.md) para revisar los diagramas, las decisiones de diseño y la demostración de los casos de uso.

## Abrir el proyecto

Usa Git, JDK 21, Node.js 22 o 24 y pnpm. La primera instalación necesita conexión. Si ya tienes el clon en VS Code, ábrelo en la carpeta que contiene `demo` y `README.md`. Para un clon nuevo, una vez publicada la rama del grupo, ejecuta lo siguiente.

```bash
git clone --branch desarrollo/grupo2-hito3 https://github.com/alex-eastman-usach/PVAP.git
cd PVAP
code .
```

## Actualizar una base del Hito 3 en Windows

Para una base de desarrollo que **ya tiene** las tablas `cupos_franja` y `documentos_tributarios_simulados`, detén el backend. Desde la raíz del clon, ejecuta en PowerShell la actualización que añade el historial. El archivo 04 crea una sola tabla si falta. Conserva usuarios, contraseñas, documentos y reservas existentes. Evita ejecutar el script de datos de muestra en esta base.

```powershell
psql -h localhost -p 5432 -U pvap_dev -d pvap_dev -v ON_ERROR_STOP=1 --single-transaction -f .\demo\database\sql\04_historial.sql
```

En la primera terminal, una vez que termine correctamente, inicia Spring Boot. La clave solicitada es la del rol de PostgreSQL. Puedes omitir la asignación de variables que ya estén en la sesión.

```powershell
Set-Location .\demo\backend
$env:PVAP_DB_URL = 'jdbc:postgresql://localhost:5432/pvap_dev'
$env:PVAP_DB_USER = 'pvap_dev'
$env:PVAP_DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Clave de pvap_dev' -AsSecureString)).Password
.\gradlew.bat bootRun --args="--spring.jpa.hibernate.ddl-auto=validate"
```

En otra terminal, desde la raíz del mismo clon, inicia Vue.

```powershell
Set-Location .\demo\frontend
pnpm install --frozen-lockfile
pnpm dev
```

Abre [la plataforma](http://127.0.0.1:5173) con tus cuentas existentes. Si la sesión anterior expiró, vuelve a ingresar. Para iniciar desde cero, elige uno de los siguientes métodos.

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

En Windows con PowerShell se puede usar `$env:PVAP_DEMO_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Clave ficticia' -AsSecureString)).Password`, `$env:PVAP_SII_MODE = 'TIMEOUT_ONCE'` y `.\gradlew.bat demoLocal` en la primera terminal. Los comandos de la segunda terminal son iguales. No guardes claves en Git.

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

Si el administrador de PostgreSQL no usa `sudo`, ejecuta el script 01 con `psql -U postgres -d postgres -f demo/database/sql/01_setup_db.sql`. Para un servidor distinto ajusta `PVAP_DB_URL` y `PVAP_DB_USER`. El perfil local crea usuarios y servicios faltantes y respeta las contraseñas de cuentas existentes. En una BD existente haz un respaldo antes de aplicar el esquema. El perfil estándar usa `validate` y requiere las tres variables de conexión y el esquema completo, incluidas las tablas de cupos e intentos. Para instalaciones nuevas, el archivo 02 incluye ambas tablas.

El script 03 es opcional. Solo sirve como muestra sobre una base de ensayo vacía, después del 02 y antes del primer arranque. Trae sus propias cuentas con la clave ficticia indicada al inicio del archivo. No lo uses para actualizar una base que ya tiene información.

## Ensayo de ambos casos

1. Entra como cliente y elige papel. Con 12,5 kg a $120 por kg se esperan $1.500 netos, $285 de IVA y $1.785 de total.
2. Selecciona una comuna cubierta, un horario libre y una frecuencia. Elige factura con RUT de prueba 76.123.456-0, razón social y giro ficticios. Prueba primero 76.123.456-7 para observar el rechazo.
3. Acepta el registro, pulsa **Revisar contratación**, revisa el resumen y confirma. En **Mis documentos** busca el código del contrato. Con TIMEOUT_ONCE, reintenta y descarga el PDF. Confirma que se conservó el folio. ACEPTAR acepta a la primera y REJECT_ONCE simula un rechazo inicial.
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
- La frecuencia es una preferencia. Cada contrato registra una sola visita. La capacidad combina un máximo de visitas y un máximo de kilos estimados por turno. El encargado se registra por nombre. El campo no identifica un vehículo.
- El importe simulado se fija al contratar. Registrar el peso real no cambia el documento. Los documentos cancelados mantienen la respuesta histórica del simulador, se presentan anulados y no se pueden descargar o reintentar. No hay cobros ni comunicación real con el SII.

### Límites configurables de prueba

Los valores iniciales ayudan a ensayar los dos casos. El grupo debe contrastarlos con el docente y la empresa. Se aceptan desde 0,01 kg hasta el máximo del material, con dos decimales. Además debe haber cupo y carga disponible en el turno. Las variables de carga reciben enteros en kg antes de iniciar el backend.

| Máximo | kg | Variable de entorno |
| --- | ---: | --- |
| Papel por retiro | 500 | `PVAP_CARGA_PAPEL` |
| Cartón por retiro | 500 | `PVAP_CARGA_CARTON` |
| Plástico por retiro | 300 | `PVAP_CARGA_PLASTICO` |
| Aceite por retiro | 200 | `PVAP_CARGA_ACEITE` |
| Químicos por retiro | 100 | `PVAP_CARGA_QUIMICO` |
| Otras categorías por retiro | 100 | `PVAP_CARGA_OTROS` |
| Mañana, entre todos los retiros | 800 | `PVAP_CARGA_MANANA` |
| Tarde, entre todos los retiros | 800 | `PVAP_CARGA_TARDE` |

Por ejemplo, después de reservar 500 kg de papel en una mañana libre, quedan un cupo y 300 kg. El servidor acepta 300 kg de cartón y rechaza 300,01 kg. Los límites se aplican al peso estimado de las reservas. El peso real se registra al cerrar y no modifica la facturación. Una reserva antigua fuera de límite no se elimina automáticamente.

### Facturación simulada

`PVAP_SII_MODE` controla la respuesta a los documentos nuevos. Por defecto, `ACEPTAR` acepta en el primer intento. `REJECT_ONCE` rechaza el primero y `TIMEOUT_ONCE` lo deja pendiente. Ambos permiten reintentar conservando el folio. El historial registra las nuevas respuestas y muestra la última información disponible de los documentos anteriores. Las fechas desconocidas aparecen como **Fecha sin registro**. Los filtros de fecha usan la contratación para incluir documentos aún sin emisión. Los totales abarcan todos los resultados filtrados, aunque la pantalla muestre cinco por página.

## Agenda semanal en desarrollo

En la misma rama del Hito 3, entra como administrador y abre **Agenda**. Al seleccionar un día se muestran los cupos y kilos por turno, las comunas y los encargados. El acceso a `GET /api/contratos/agenda?desde=2026-12-29` requiere el rol de administrador. La fecha del ejemplo se puede cambiar.

Cuando un mismo nombre aparece en varias visitas programadas en una franja del día, la agenda sugiere revisar el recorrido. Dos direcciones podrían formar parte de una misma ruta. Queda pendiente validar el tiempo de viaje. **Ver en Google Maps** abre una búsqueda externa con dirección, comuna y país. Usa direcciones ficticias. La reserva funciona sin abrir ese enlace.

Para el Hito 4 se propone evaluar la capacidad por vehículo, los tiempos entre comunas y una posible API de rutas, según el desafío que defina el equipo docente.
