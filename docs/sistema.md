# Descripción y requisitos

El sitio presenta la historia, arquitectura y ubicación del Museo Astronómico de Shanghái. El catálogo de demostración se administra desde el portal y se consulta en público. Las transacciones académicas se registran en USD simulados.

## Requerimientos funcionales

| Usuario | Funcionalidades |
| --- | --- |
| Visitante | Consultar historia, galería, visita y exposiciones. Buscar por nombre y categoría. Solicitar una cuenta de cliente. |
| Administrador | Consultar totales y actividad reciente. Crear, consultar, editar y bloquear cuentas. Cambiar roles, revisar y resolver solicitudes. Filtrar usuarios por bloqueo y por estado de solicitud. Consultar y filtrar la bitácora. |
| Empleado | Crear, listar, consultar, editar y archivar exposiciones. Filtrar por nombre, categoría o disponibilidad. Consultar compras por intervalo de fechas y abrir su comprobante. |
| Cliente aprobado | Consultar perfil y catálogo. Elegir de 1 a 20 entradas, revisar y confirmar la compra. Consultar su historial y detalle. Cambiar contraseña y cerrar sesión. |

El registro público queda pendiente hasta la decisión del administrador. Las cuentas creadas manualmente por administración están habilitadas desde el alta. La desactivación de usuarios se realiza por bloqueo lógico. El archivado de exposiciones preserva las referencias de los comprobantes y retira la exposición del catálogo.

El resumen de compra vive en la sesión. Generar otro resumen sustituye el pendiente. Si se reenvía una confirmación ya registrada, el cliente vuelve a su comprobante incluso después de generar otro resumen. El servidor revalida precio y disponibilidad al confirmar y usa un UUID único para que reenviar la confirmación devuelva la misma compra. Cada comprobante conserva el título y el precio unitario al momento de compra.

## Requerimientos no funcionales

- Autenticación con BCrypt, sesiones de 30 minutos y rotación del identificador al ingresar. CSRF en formularios y permisos por ruta en el servidor.
- Revocación de sesiones vigentes al bloquear una cuenta o modificar su correo, rol o contraseña.
- Integridad referencial en PostgreSQL y transacciones para cambios que incluyen auditoría.
- Vistas responsivas, formularios etiquetados, foco visible, navegación por teclado, mensajes accesibles y respeto por la preferencia de movimiento reducido. La meta de accesibilidad es WCAG 2.2 AA.
- Variables de entorno para las credenciales y compatibilidad con despliegue WAR en Tomcat externo.
- Fechas de auditoría persistidas como instantes. La interfaz y los filtros por día usan America/Guayaquil. El horario de visita se interpreta en hora local de Shanghái.

## Mapa del sitio

```mermaid
flowchart TD
  inicio["Inicio /"] --> museo["El museo /museo"]
  museo --> visita["Información de visita #visita"]
  inicio --> catalogo["Catálogo /exposiciones"]
  catalogo --> detalle["/exposiciones/{id}"]
  inicio --> login["/login"]
  login --> registro["/registro"]
  login --> panel["/panel"]
  panel --> admin["/admin"]
  admin --> usuarios["Usuarios · altas, edición y bloqueo"]
  admin --> aprobaciones["Aprobaciones"]
  admin --> bitacora["Bitácora"]
  panel --> empleado["/empleado"]
  empleado --> exp["Exposiciones · alta, detalle, edición y archivo"]
  empleado --> compras["Compras de clientes"]
  panel --> cliente["/cliente"]
  cliente --> perfil["Perfil y cambio de contraseña"]
  cliente --> catalogo
  detalle --> cantidad["Cantidad · /cliente/comprar/{id}"]
  cantidad --> confirmar["Resumen y confirmación"]
  confirmar --> comprobante["Comprobante"]
  cliente --> historial["Historial personal"]
  historial --> comprobante
```
