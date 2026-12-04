# Inventario Industrial

Estudiante: Santiago Mesa
Asignatura: Aplicativos Móviles · Proyecto final (tercer corte)

## Negocio

Empresa que maneja un almacén de materiales industriales (cables, protecciones eléctricas, aislantes). Cada material tiene código, descripción, unidad, precio, fabricante, stock, utilidad y fotografía.

La app permite consultar y administrar las existencias desde un servidor común, solicitar materiales respetando el stock, llevar el historial de cada usuario, fotografiar los materiales (con aviso de poca luz) y cotizar en dólares.

## Usuarios de prueba

| Usuario | Contraseña |
|---|---|
| `almacenista` | `almacen123` |
| `operario` | `operario123` |

Es un inicio de sesión básico y local (tabla `usuarios` de Room), sin tokens.

## APIs

### 1. API propia (MockAPI): CRUD completo

URL base: `https://6b06196557fa1297bb557153.mockapi.io/Inventario/`

| Método | Ruta | Uso en la app |
|---|---|---|
| GET | `materiales` | Al iniciar sesión y con el botón Actualizar o Reintentar |
| POST | `materiales` | Nuevo material y "Cargar materiales de ejemplo" |
| PUT | `materiales/{id}` | Editar, ingresar stock y confirmar una solicitud |
| DELETE | `materiales/{id}` | Eliminar un material |

### 2. API externa: tasa de cambio

`GET https://open.er-api.com/v6/latest/USD` ([ExchangeRate-API](https://www.exchangerate-api.com), sin clave).

Muestra en Inicio cuántos pesos colombianos vale un dólar y en el detalle el precio de cada material en dólares, para cotizar con proveedores que venden en esa moneda. Maneja carga, ausencia de datos y errores; si no hay internet muestra la última tasa guardada.

## Room

| Tabla | Contenido |
|---|---|
| `materiales` | Copia local de la API, más el id remoto y la ruta de la foto |
| `movimientos` | Entradas y salidas, con el usuario que las registró |
| `usuarios` | Usuarios de prueba |
| `solicitudes` y `solicitud_items` | Pedidos confirmados por cada usuario |

La base de datos está en la versión 2 e incluye la migración desde la versión 1. El servidor es la fuente principal: sin internet se pueden **consultar** los datos guardados, pero crear, editar, eliminar y mover stock requieren conexión. Al sincronizar, lo que no existe en el servidor se quita de la copia local.

## Multiusuario

Depende del usuario activo: **Historial** (Mis solicitudes), **Mis movimientos** en el detalle y la solicitud en curso. Al cerrar sesión se vacían la solicitud, la búsqueda y los filtros. El inventario y las fotografías son comunes a todos. La sesión se mantiene al cerrar la app.

## Sensor de luz (`Sensor.TYPE_LIGHT`)

Se usa al fotografiar un material. Con menos de 40 lux aparece el aviso "Poca luz" y se enciende la linterna; el aviso se quita al superar 80 lux. La linterna también se puede manejar a mano. El sensor se registra solo mientras la cámara está visible. Si el equipo no tiene sensor, se informa y la cámara sigue funcionando.

## Cámara

CameraX. La foto se guarda en el almacenamiento interno de la app y su ruta en Room, por lo que se conserva al reiniciar. Solo existe en el equipo donde se tomó (no se sube a la API). Se manejan el permiso denegado (con acceso a los ajustes), la falta de cámara y los errores de captura.

## Robustez

Indicador de carga, lista vacía, errores de red con **Reintentar**, validación de formularios, código repetido, botones bloqueados mientras se envía (sin envíos duplicados), revisión del stock en el servidor antes de confirmar y conservación del formulario al rotar la pantalla.

Limitación conocida: si la red se cae en la mitad de una solicitud de varios materiales, quedan registrados los que el servidor aceptó y los demás siguen en la solicitud.

## Arquitectura

```
app/src/main/java/com/example/inventarioindustrial
├── model/           Material, Movimiento, Solicitud y Usuario
├── data/
│   ├── remote/      Retrofit: MaterialesApi y TasaCambioApi
│   ├── local/       Room: entidades, DAOs y base de datos
│   ├── repository/  Inventario, Usuario y TasaCambio
│   └── session/     usuario con sesión abierta
├── viewmodel/       Inventario, Sesion y TasaCambio (StateFlow)
├── sensor/          sensor de luz
├── ui/              screens, components y theme (Compose, Material 3)
└── MainActivity.kt  sesión y navegación
```

## Cómo ejecutar

1. Abrir la carpeta `InventarioIndustrial` en Android Studio y esperar la sincronización de Gradle.
2. Ejecutar en un teléfono o emulador (minSdk 26) con internet.
3. APK instalable: [`apk/InventarioIndustrial-debug.apk`](apk/InventarioIndustrial-debug.apk) (se genera con `./gradlew assembleDebug`).

## Cómo probar

1. Iniciar sesión como `almacenista`. Si el servidor está vacío, pulsar **Cargar materiales de ejemplo**.
2. **Crear:** Inicio → Nuevo material → Tomar foto → completar → Guardar.
3. **Sensor:** en la cámara, tapar el sensor de luz (parte superior del teléfono).
4. **Editar y eliminar:** abrir un material → Editar o Eliminar.
5. **Solicitud:** Almacén → Agregar → Solicitud → Confirmar pedido → Historial.
6. **Multiusuario:** cerrar sesión, entrar como `operario` y revisar que el historial es otro.
7. **Sin internet:** activar modo avión, pulsar Actualizar e intentar confirmar; luego Reintentar.
8. **Persistencia:** cerrar la app por completo y abrirla de nuevo.

Presentación del pitch: [`docs/Pitch_InventarioIndustrial.pdf`](docs/Pitch_InventarioIndustrial.pdf)
