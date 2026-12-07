# Base de datos PostgreSQL

## Modelo lógico

```mermaid
erDiagram
  ROL ||--o{ USUARIO : asigna
  USUARIO ||--o| APROBACION : solicita
  USUARIO |o--o{ APROBACION : resuelve
  USUARIO ||--o{ COMPRA : realiza
  COMPRA ||--|{ DETALLE_COMPRA : contiene
  EXPOSICION ||--o{ DETALLE_COMPRA : referencia
  BITACORA {
    string responsable
    string accion
    instant fecha
    string ip
    string entidad
    integer identificador
  }
```

La bitácora conserva el correo que identificaba al responsable al producirse el evento. El par entidad–identificador permite auditar varias clases de registro y conservar los eventos aunque luego cambien los datos del actor. En un fallo de autenticación sin cuenta identificable, el responsable se registra como `visitante`.

## Modelo físico

```mermaid
erDiagram
  roles ||--o{ usuarios : rol
  usuarios ||--o| aprobaciones : usuario_id
  usuarios |o--o{ aprobaciones : responsable_id
  usuarios ||--o{ compras : usuario_id
  compras ||--|{ detalle_compra : compra_id
  exposiciones ||--o{ detalle_compra : exposicion_id
  roles {
    varchar codigo PK
  }
  usuarios {
    bigint id PK
    varchar nombre
    varchar correo UK
    varchar password_hash
    varchar rol FK
    boolean bloqueado
    bigint revision_sesion
    timestamptz creado
  }
  aprobaciones {
    bigint id PK
    bigint usuario_id FK,UK
    varchar estado
    bigint responsable_id FK
    timestamptz solicitado
    timestamptz decidido
  }
  exposiciones {
    bigint id PK
    varchar nombre
    varchar descripcion
    varchar categoria
    date fecha
    varchar imagen
    numeric precio
    boolean disponible
    boolean eliminada
  }
  compras {
    bigint id PK
    bigint usuario_id FK
    uuid referencia UK
    timestamptz fecha
    numeric total
  }
  detalle_compra {
    bigint id PK
    bigint compra_id FK
    bigint exposicion_id FK
    varchar titulo
    integer cantidad
    numeric precio_unitario
  }
  bitacora {
    bigint id PK
    varchar responsable
    varchar accion
    timestamptz fecha
    varchar ip
    varchar entidad
    bigint identificador
    varchar descripcion
  }
```

El DDL define las longitudes, precisiones, nulabilidad e índices. Hay unicidad para el correo normalizado, el usuario asociado a la solicitud, la referencia de compra y el par compra–exposición. Los índices cubren rol, fecha, disponibilidad, estados y consultas de historial y bitácora. [Script SQL](../database/museo_shanghai.sql)
