# Museo Astronómico de Shanghái

Proyecto académico de Programación y Plataformas Web de la Universidad Politécnica Salesiana. Incluye un sitio público sobre el museo y una aplicación con tres roles para administrar cuentas, gestionar exposiciones y simular la compra de entradas.

Java 25 · Spring Boot 3.5.16 · Spring MVC y Security · Spring Data JPA · PostgreSQL · Thymeleaf · Bootstrap 5.3.8 · Maven · Tomcat 10.1

## Abrir en el IDE

Abre esta carpeta como proyecto Maven o importa `pom.xml` desde IntelliJ IDEA, Eclipse/STS, NetBeans o VS Code con el soporte para Java y Maven. Selecciona JDK 25 para el proyecto y para Maven. La clase principal es `com.museo.shanghai.MuseoApplication`.

## VS Code en Windows

1. Extrae el ZIP y abre en VS Code la carpeta interna `museo-shanghai`, que contiene `pom.xml` y `.vscode`.
2. Instala JDK 25, VS Code y PostgreSQL. Instala las extensiones recomendadas **Extension Pack for Java** y **Spring Boot Extension Pack**. En la paleta de comandos, abre **Java: Configure Java Runtime** y verifica que el proyecto Maven usa Java 25. El nivel Java del proyecto está definido en `pom.xml`. Si usas Maven desde PowerShell, instala también Maven, configura `JAVA_HOME`, y verifica con `mvn -v` que utiliza Java 25.
3. Completa la sección **PostgreSQL local**. Puedes usar **SQL Shell (psql)** con una cuenta administradora para crear el rol y las bases. Para ejecutar el comando de inicialización desde PowerShell, agrega al `PATH` la carpeta `bin` de PostgreSQL o invoca `psql.exe` con su ruta completa.
4. En la terminal PowerShell de VS Code ejecuta `Copy-Item .env.example .env`. Edita el archivo local `.env` y asigna `DB_PASSWORD` y, para probar los paneles, los correos y contraseñas de las cuentas iniciales `MUSEO_ADMIN_*` y `MUSEO_EMPLEADO_*`. Usa una entrada `NOMBRE=valor` por línea. El depurador carga el archivo automáticamente.
5. En **Ejecutar y depurar**, selecciona **Museo Shanghái · Spring Boot local**. Pulsa **F5** para depurar o **Ctrl+F5** para ejecutar. Cuando termine de arrancar, abre `http://localhost:8080/`.

Para probar los tres perfiles, inicia sesión con las cuentas iniciales de administración y empleado. Crea la cuenta de cliente desde el portal y aprueba su solicitud desde el panel administrativo.

## PostgreSQL local

Crea una base `museo` y el usuario de aplicación `museo` como propietario. Con `psql` y una cuenta administradora de tu instancia local:

```sql
CREATE ROLE museo LOGIN;
\password museo
CREATE DATABASE museo OWNER museo;
CREATE DATABASE museo_pruebas OWNER museo;
```

En la raíz del proyecto, inicializa la base de la aplicación. El comando pide la contraseña del usuario PostgreSQL.

```bash
psql -h localhost -U museo -d museo -v ON_ERROR_STOP=1 -f database/museo_shanghai.sql
psql -h localhost -U museo -d museo -v ON_ERROR_STOP=1 -f database/migracion_imagenes.sql
```

El script crea tablas, claves, índices, los tres roles y tres exposiciones de demostración. Hibernate valida el esquema en cada arranque. Spring Boot deja desactivada la ejecución automática del SQL durante el arranque normal.

## Actualizar una base existente y subir imágenes

Si ya tienes la base `museo`, abre **pgAdmin 4 → Databases → museo → Query Tool** con la cuenta propietaria. Abre `database/migracion_imagenes.sql` con el icono de carpeta y ejecútalo con **F5**. Este paso es obligatorio antes de arrancar la versión nueva. La migración conserva las exposiciones y sus claves de imagen originales.

Opcionalmente, ejecuta después `database/migracion_imagenes_anteriores.sql` para copiar a PostgreSQL las imágenes de `cosmos`, `luna` y `tierra`. El script omite las exposiciones con una imagen ya guardada. Las imágenes históricas empaquetadas siguen disponibles como respaldo. Las exposiciones que usen TON 618 siguen mostrando el recurso empaquetado. Puedes reemplazarlo por una imagen guardada en PostgreSQL desde el panel de empleado.

Desde VS Code inicia **Museo Shanghái · Spring Boot local** con **F5** y abre `http://localhost:8080/`. Entra como empleado y selecciona **Exposiciones → Nueva exposición**. Completa el formulario y usa **Imagen de la exposición** para elegir un JPG, JPEG, PNG o WebP de hasta **5 MB** y **20 megapíxeles**. Guarda y comprueba la tarjeta del catálogo. Al editar puedes dejar el campo vacío para conservar la imagen.

En pgAdmin puedes consultar los metadatos de las imágenes guardadas sin mostrar sus bytes:

```sql
SELECT e.id, e.nombre AS exposicion, i.imagen_nombre, i.imagen_tipo,
       octet_length(i.imagen_datos) AS bytes
FROM exposiciones e
JOIN exposicion_imagenes i ON i.exposicion_id = e.id
ORDER BY e.id;
```

## Arrancar y probar los tres roles

Copia `.env.example` a `.env`. Configura `DB_PASSWORD` y los cuatro valores `MUSEO_ADMIN_*` y `MUSEO_EMPLEADO_*` con correos de prueba distintos y contraseñas propias de al menos 8 caracteres y como máximo 72 bytes UTF-8. Si eliges otro host, puerto, usuario, base o esquema, actualiza también las variables correspondientes. El arranque crea estas cuentas si los correos aún están libres. Puedes retirar las variables de inicialización después del primer arranque.

En Bash, carga las variables en el proceso que ejecutará Maven. Usa comillas simples al escribir valores de `.env` que contengan espacios o caracteres especiales de Bash. También puedes configurar las mismas variables en la configuración de ejecución de tu IDE.

```bash
set -a
. ./.env
set +a
mvn spring-boot:run
```

Abre `http://localhost:8080/`. Inicia sesión con las cuentas iniciales para probar los paneles de administrador y empleado. Para probar el flujo completo de cliente, usa **Crear cuenta**, aprueba la solicitud desde el panel administrativo e ingresa con las credenciales del registro.

## Pruebas y WAR

Usa una base dedicada cuyo nombre termine en `_pruebas`. La suite inicializa el esquema de pruebas y limpia las tablas transaccionales antes de cada caso. Los datos de demostración del catálogo permanecen disponibles. `TEST_DB_URL`, `TEST_DB_USER` y `TEST_DB_PASSWORD` apuntan exclusivamente a esa base. Si ya cargaste el perfil local como se indica arriba, para la configuración por defecto basta con ejecutar:

```bash
export TEST_DB_USER=museo TEST_DB_PASSWORD="$DB_PASSWORD"
export TEST_DB_URL=jdbc:postgresql://localhost:5432/museo_pruebas
mvn clean verify
```

El resultado es `target/museo-shanghai.war`. También es ejecutable con `java -jar target/museo-shanghai.war` usando las variables locales. Si ya ejecutaste la suite y solo quieres volver a empaquetar el WAR, usa `mvn -DskipTests package`.

## Tomcat institucional

Solicita al administrador institucional los datos de conexión de Tomcat y PostgreSQL. Tomcat debe ser 10.1.x y ejecutarse con Java 25. La aplicación usa el espacio de nombres Jakarta. Tomcat 9 emplea la API Servlet anterior.

Configura el esquema institucional y ejecuta el SQL una vez con el propietario autorizado. Configura las variables de entorno en el servicio Tomcat, activa `SPRING_PROFILES_ACTIVE=prod` y publica el WAR como `museo-shanghai.war`. Abre el contexto `/museo-shanghai/` por la URL HTTPS institucional. El puerto 8085 puede quedar detrás del proxy HTTPS. Los detalles de conexión, permisos y comprobación están en la guía de despliegue. [Despliegue](docs/despliegue.md)

## GitHub

Crea un repositorio vacío en GitHub. Ejecuta estos comandos desde la raíz del proyecto y sustituye `TU_USUARIO` por el nombre de tu cuenta.

```bash
git init -b main
git add .
git status --short
git commit -m "Implementar portal académico Museo Astronómico de Shanghái"
git remote add origin https://github.com/TU_USUARIO/museo-shanghai.git
git push -u origin main
```

`.env` y `target/` están excluidos. Configura tu nombre y correo en Git si aún no lo has hecho. GitHub o tu IDE solicitará autenticación para el envío.

## Documentación

- [Descripción, requisitos y mapa del sitio](docs/sistema.md)
- [Diagramas C4 de contexto y contenedores](docs/arquitectura.md)
- [Modelos lógico y físico de PostgreSQL](docs/base-de-datos.md)
- [Configuración y despliegue](docs/despliegue.md)
- [Plan de pruebas y accesibilidad](docs/pruebas.md)
- [Fuentes y créditos de imágenes](docs/fuentes.md)
