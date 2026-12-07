# Arquitectura

## C4 nivel 1 · contexto

```mermaid
flowchart LR
  V["Persona: visitante y cliente"]
  E["Persona: empleado"]
  A["Persona: administrador"]
  S["Sistema: Portal académico del Museo Astronómico de Shanghái"]
  V -->|"Consulta, registra y compra entradas simuladas"| S
  E -->|"Gestiona exposiciones y consulta compras"| S
  A -->|"Gestiona cuentas, solicitudes y auditoría"| S
```

## C4 nivel 2 · contenedores

```mermaid
flowchart LR
  B["Navegador web<br/>HTML, CSS, Bootstrap y JavaScript"]
  subgraph SISTEMA["Portal académico"]
    subgraph WAR["Aplicación Spring Boot · WAR en Apache Tomcat"]
      MVC["Spring Security / Spring MVC"]
      VISTA["Thymeleaf · HTML del servidor"]
      NEGOCIO["Servicios de negocio · cuentas, catálogo, entradas y bitácora"]
      JPA["Spring Data JPA / Hibernate"]
      MVC -->|"Llamadas Java"| NEGOCIO
      NEGOCIO -->|"Repositorios Java"| JPA
      MVC -->|"Modelo de vista"| VISTA
    end
    BD[("PostgreSQL")]
    JPA <-->|"JDBC · protocolo PostgreSQL (TLS según configuración)"| BD
  end
  B -->|"HTTPS · GET y formularios POST"| MVC
  VISTA -->|"HTTPS · respuestas HTML"| B
```

Thymeleaf, los servicios y los repositorios forman parte del mismo WAR. El navegador envía formularios HTML y recibe páginas HTML. Spring Security autoriza la ruta antes de invocar el controlador. Los servicios transaccionales concentran las reglas de escritura y guardan el evento de auditoría junto con la operación correspondiente. Los eventos de autenticación se registran en los manejadores de Spring Security.
