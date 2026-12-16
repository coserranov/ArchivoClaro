# Archivo Claro · Servicio de digitalización

EFT DSY1102 Programación Orientada a Objetos (Duoc UC).
Aplicación de escritorio JavaFX (MVC) con patrón DAO/Repository y persistencia en MySQL (probado con el MySQL/MariaDB de XAMPP).

**Variante elegida:** regla **R1 · Avance de estado** (el docente permitió elegirla). Los requisitos de interfaz I1 a I4 están todos implementados.

## Cómo ejecutar

1. **Iniciar MySQL**: abrir el XAMPP Control Panel y apretar **Start** en la fila MySQL (Apache solo hace falta para phpMyAdmin).
2. **Base de datos**: entrar a `http://localhost/phpmyadmin` → pestaña **Importar** → elegir `sql/archivo_claro.sql` → **Importar**. Crea la base `archivo_claro` con datos ficticios.
3. **Conexión**: `dao/ConexionBD.java` ya usa los valores de XAMPP (`localhost:3306`, usuario `root`, sin clave). Si le pusieron clave a root, cambiar `CLAVE`.
4. **Variante**: `config/ConfigVariante.java` tiene `REGLA_ASIGNADA = Regla.R1`.
5. **Ejecutar**: `mvn clean javafx:run` (o en NetBeans/IntelliJ: abrir como proyecto Maven y ejecutar el objetivo `javafx:run`).

Requiere JDK 17 o superior y MySQL 8 o el MySQL/MariaDB de XAMPP.

## Estructura

```
src/main/java/cl/duoc/archivoclaro/
├── App.java                      Clase de inicio: arma DAO -> Repository y carga la vista principal
├── modelo/                       EA1 · Modelo OOP
│   ├── IValorizable              Interfaz (C3): calcularValor()
│   ├── TrabajoDigitalizacion     Clase abstracta (C1): código, descripción, fecha, estado, institución
│   ├── Fotografia                Subtipo: imágenes, resolución, color  -> su propio calcularValor()
│   ├── DocumentoEncuadernado     Subtipo: páginas, conservación       -> su propio calcularValor()
│   ├── Institucion               Entidad relacionada (C4), 1 a N
│   ├── EstadoTrabajo             Lista cerrada de estados (C6)
│   ├── Resolucion, Conservacion  Listas cerradas con su precio/recargo
│   └── ValidacionException       Excepción propia para datos inválidos (C7)
├── dao/                          EA3 · Acceso a datos
│   ├── ConexionBD                Parámetros centralizados, obtenerConexion() y cerrar()
│   ├── ITrabajoDAO, IInstitucionDAO   Contratos
│   ├── TrabajoDAOMySQL, InstitucionDAOMySQL   Implementación con PreparedStatement
│   └── AccesoDatosException      Envuelve SQLException
├── repositorio/TrabajoRepository  Centraliza operaciones, colecciones en memoria y reglas R1-R4
├── controlador/                  EA2 · Controladores MVC
│   ├── PrincipalController       Tabla, búsqueda, filtro, indicadores, eliminar, avanzar estado
│   └── FormularioController      Registro/edición con validación
└── config/ConfigVariante         Regla asignada y límites de la ficha
src/main/resources/cl/duoc/archivoclaro/
├── vistas/principal.fxml, formulario.fxml   (editables en Scene Builder)
└── css/estilos.css               Hoja de estilos propia (RF7, I1, I2)
sql/archivo_claro.sql             Script de la base de datos
docs/MER_archivo_claro.png        Modelo entidad-relación (fuente: mer_archivo_claro.dot)
```

## Valorización (C2)

| Tipo | Regla |
|---|---|
| Fotografía | imágenes × ($300 a 300 dpi · $500 a 600 dpi · $800 a 1.200 dpi), + $100 por imagen si es a color |
| Documento encuadernado | páginas × $150, + $5.000 si la conservación es delicada |

## Dónde está cada indicador (para la defensa)

| Indicador | Dónde mostrarlo |
|---|---|
| 1.2 Control y sobrecarga | `calcularValor()` / `calcularValor(double)`; `coincide(t, texto)` / `coincide(t, texto, tipo)`; constructores sobrecargados en el modelo |
| 1.3 Encapsulamiento | Atributos `private`, `codigo` es `final` y sin setter; setters validan |
| 1.4 Herencia, abstracta, interfaz | `TrabajoDigitalizacion` abstracta implementa `IValorizable`; dos subclases |
| 1.5 Polimorfismo y excepciones | `calcularValor()`, `getTipo()`, `getDetalle()` redefinidos; `ValidacionException`, `AccesoDatosException`, `NumberFormatException` capturadas por separado |
| 1.6 Colecciones | `ArrayList` de trabajos (orden de la tabla) y `LinkedHashMap` de instituciones (búsqueda por código); `Iterator.remove()` al eliminar |
| 2.5 Tabla observable | `ObservableList` → `FilteredList` → `SortedList` en `PrincipalController` |
| 2.6 Navegación | `abrirFormulario()` abre la vista modal, le pasa el Repository/trabajo y lee `getResultado()` al cerrar |
| 2.7 / 3.4 DAO/Repository | El Repository recibe las interfaces DAO en el constructor; solo `App` conoce las clases MySQL |
| 3.3 SQL parametrizado | Todas las sentencias en `TrabajoDAOMySQL` usan `?`; las escrituras verifican filas afectadas; insertar/actualizar usan transacción |

**Flujo completo (IL 3.5), ejemplo "Guardar":** botón Guardar → `FormularioController.onGuardar()` valida y construye el objeto → `TrabajoRepository.registrar()` aplica reglas → `TrabajoDAOMySQL.insertar()` ejecuta INSERT en MySQL → el Repository agrega el objeto a su lista → al cerrar el formulario, `PrincipalController.refrescarTabla()` copia la lista a la `ObservableList` → la tabla y los indicadores se actualizan.

## Reglas de variante

La regla activa es **R1**. Las otras tres quedan programadas pero desactivadas; solo se activan cambiando `REGLA_ASIGNADA`.

- **R1 (activa)** el estado solo avanza al siguiente; un trabajo Cerrado no se edita ni elimina (botones deshabilitados + validación en el Repository).
- **R2** máximo 5 trabajos por institución.
- **R3** máximo 8 trabajos activos (no Cerrados) por tipo.
- **R4** 10 % de descuento a cada trabajo de una institución con 3 o más; se recalcula en cada operación y la tabla lo marca con "(−10 %)".

## Trabajo con Git (sugerencia)

```
git init && git add . && git commit -m "Estructura inicial del proyecto Maven JavaFX"
git branch -M main && git remote add origin <URL> && git push -u origin main
```
Invitar al docente como colaborador el mismo día. Cada integrante trabaja en su rama (`feature/modelo`, `feature/dao-mysql`, `feature/vistas`, …), hace commits pequeños con mensajes descriptivos desde su propia cuenta y los integra a `main` con pull request. La rúbrica pide al menos 10 commits repartidos en el período y de ambos integrantes.

Entrega en AVA: ZIP del proyecto **con la carpeta `.git`**, sin `target/`, junto al script SQL y el MER (ya están en `sql/` y `docs/`).
