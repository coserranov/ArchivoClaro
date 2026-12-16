package cl.duoc.archivoclaro.repositorio;

import cl.duoc.archivoclaro.config.ConfigVariante;
import cl.duoc.archivoclaro.config.ConfigVariante.Regla;
import cl.duoc.archivoclaro.dao.AccesoDatosException;
import cl.duoc.archivoclaro.dao.IInstitucionDAO;
import cl.duoc.archivoclaro.dao.ITrabajoDAO;
import cl.duoc.archivoclaro.modelo.EstadoTrabajo;
import cl.duoc.archivoclaro.modelo.Institucion;
import cl.duoc.archivoclaro.modelo.TrabajoDigitalizacion;
import cl.duoc.archivoclaro.modelo.ValidacionException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository (IL 2.7): centraliza todas las operaciones sobre los trabajos.
 * Trabaja solo con las interfaces DAO (no conoce la implementacion MySQL),
 * mantiene la coleccion en memoria sincronizada con la base de datos
 * y aplica las reglas de negocio antes de persistir.
 * El controlador solo interactua con esta clase.
 */
public class TrabajoRepository {

    private final ITrabajoDAO trabajoDAO;
    private final IInstitucionDAO institucionDAO;

    // Colecciones tipadas (IL 1.6)
    private final List<TrabajoDigitalizacion> trabajos = new ArrayList<>();         // orden de la tabla
    private final Map<String, Institucion> instituciones = new LinkedHashMap<>();   // busqueda por codigo

    public TrabajoRepository(ITrabajoDAO trabajoDAO, IInstitucionDAO institucionDAO) {
        this.trabajoDAO = trabajoDAO;
        this.institucionDAO = institucionDAO;
    }

    /** Carga desde la base de datos las instituciones y los trabajos. */
    public void cargar() throws AccesoDatosException {
        instituciones.clear();
        for (Institucion i : institucionDAO.listarTodas()) {
            instituciones.put(i.getCodigo(), i);
        }
        trabajos.clear();
        for (TrabajoDigitalizacion t : trabajoDAO.listarTodos()) {
            // se reutiliza la misma instancia de Institucion para todos sus trabajos
            Institucion compartida = instituciones.get(t.getInstitucion().getCodigo());
            if (compartida != null) {
                try {
                    t.setInstitucion(compartida);
                } catch (ValidacionException e) {
                    // no ocurre: compartida nunca es null
                }
            }
            trabajos.add(t);
        }
    }

    // =========================================================== consultas

    public List<TrabajoDigitalizacion> listarTrabajos() {
        return Collections.unmodifiableList(trabajos);
    }

    public List<Institucion> listarInstituciones() {
        return new ArrayList<>(instituciones.values());
    }

    public boolean existeCodigo(String codigo) {
        for (TrabajoDigitalizacion t : trabajos) {
            if (t.getCodigo().equalsIgnoreCase(codigo.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean existeInstitucion(String codigo) {
        return instituciones.containsKey(codigo.trim().toUpperCase());
    }

    /** Busca por codigo del trabajo o por nombre de la institucion (RF3). */
    public boolean coincide(TrabajoDigitalizacion t, String texto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        String criterio = texto.trim().toLowerCase();
        return t.getCodigo().toLowerCase().contains(criterio)
                || t.getInstitucion().getNombre().toLowerCase().contains(criterio);
    }

    /** Sobrecarga: ademas del texto, filtra por tipo ("Todos" o el nombre del tipo) (I3). */
    public boolean coincide(TrabajoDigitalizacion t, String texto, String tipo) {
        boolean tipoOk = tipo == null || tipo.equals("Todos") || t.getTipo().equals(tipo);
        return tipoOk && coincide(t, texto);
    }

    public int contarPorInstitucion(Institucion institucion) {
        int cantidad = 0;
        for (TrabajoDigitalizacion t : trabajos) {
            if (t.getInstitucion().equals(institucion)) {
                cantidad++;
            }
        }
        return cantidad;
    }

    /** Trabajos de un tipo que no estan en el ultimo estado (para R3). */
    public int contarActivosPorTipo(String tipo) {
        int cantidad = 0;
        for (TrabajoDigitalizacion t : trabajos) {
            if (t.getTipo().equals(tipo) && t.estaActivo()) {
                cantidad++;
            }
        }
        return cantidad;
    }

    /**
     * Valor que se muestra en la tabla. Llama a calcularValor() de forma
     * polimorfica; si la regla asignada es R4 y la institucion tiene 3 o mas
     * trabajos, usa la sobrecarga con descuento.
     */
    public int valorFinal(TrabajoDigitalizacion t) {
        if (tieneDescuento(t)) {
            return t.calcularValor(ConfigVariante.PORCENTAJE_DESCUENTO);
        }
        return t.calcularValor();
    }

    public boolean tieneDescuento(TrabajoDigitalizacion t) {
        return ConfigVariante.aplica(Regla.R4)
                && contarPorInstitucion(t.getInstitucion()) >= ConfigVariante.MINIMO_PARA_DESCUENTO;
    }

    /** Suma del valor calculado de todos los trabajos registrados (I4). */
    public long totalValor() {
        long total = 0;
        for (TrabajoDigitalizacion t : trabajos) {
            total += valorFinal(t);
        }
        return total;
    }

    /** Propone el siguiente codigo libre: ARC-0001, ARC-0002, ... */
    public String sugerirCodigo() {
        int mayor = 0;
        for (TrabajoDigitalizacion t : trabajos) {
            mayor = Math.max(mayor, Integer.parseInt(t.getCodigo().substring(4)));
        }
        return String.format("ARC-%04d", mayor + 1);
    }

    /** Propone el siguiente codigo libre de institucion: INS-001, INS-002, ... */
    public String sugerirCodigoInstitucion() {
        int mayor = 0;
        for (String codigo : instituciones.keySet()) {
            mayor = Math.max(mayor, Integer.parseInt(codigo.substring(4)));
        }
        return String.format("INS-%03d", mayor + 1);
    }

    // =========================================================== operaciones

    /** RF1: registra un trabajo nuevo (y su institucion, si es nueva). */
    public void registrar(TrabajoDigitalizacion nuevo) throws ValidacionException, AccesoDatosException {
        if (existeCodigo(nuevo.getCodigo())) {
            throw new ValidacionException("El código " + nuevo.getCodigo() + " ya está registrado. Use otro código.");
        }
        if (nuevo.getEstado() != EstadoTrabajo.inicial()) {
            throw new ValidacionException("Todo trabajo nuevo debe comenzar en estado " + EstadoTrabajo.inicial() + ".");
        }
        boolean institucionNueva = !instituciones.containsKey(nuevo.getInstitucion().getCodigo());
        validarLimiteInstitucion(nuevo.getInstitucion());
        validarCapacidadTipo(nuevo.getTipo());

        if (institucionNueva) {
            registrarInstitucion(nuevo.getInstitucion());
        } else {
            nuevo.setInstitucion(instituciones.get(nuevo.getInstitucion().getCodigo()));
        }
        trabajoDAO.insertar(nuevo);       // primero la base de datos...
        trabajos.add(nuevo);              // ...y solo si funciona, la coleccion
    }

    /** RF4: reemplaza el trabajo que tiene el mismo codigo por la version editada. */
    public void actualizar(TrabajoDigitalizacion editado) throws ValidacionException, AccesoDatosException {
        TrabajoDigitalizacion original = buscarPorCodigo(editado.getCodigo());
        if (original == null) {
            throw new ValidacionException("El trabajo " + editado.getCodigo() + " ya no existe.");
        }
        if (!original.getTipo().equals(editado.getTipo())) {
            throw new ValidacionException("No se puede cambiar el tipo de un trabajo ya registrado.");
        }

        if (ConfigVariante.aplica(Regla.R1)) {
            if (original.getEstado().esUltimo()) {
                throw new ValidacionException("El trabajo está " + original.getEstado()
                        + " y no puede editarse (regla R1).");
            }
            EstadoTrabajo siguiente = original.getEstado().siguiente();
            if (editado.getEstado() != original.getEstado() && editado.getEstado() != siguiente) {
                throw new ValidacionException("El estado solo puede avanzar de " + original.getEstado()
                        + " a " + siguiente + " (regla R1).");
            }
        }

        boolean cambiaInstitucion = !original.getInstitucion().equals(editado.getInstitucion());
        if (cambiaInstitucion) {
            validarLimiteInstitucion(editado.getInstitucion());
        }
        if (!original.estaActivo() && editado.estaActivo()) {
            validarCapacidadTipo(editado.getTipo());   // vuelve a ocupar un cupo activo
        }

        if (!instituciones.containsKey(editado.getInstitucion().getCodigo())) {
            registrarInstitucion(editado.getInstitucion());
        } else {
            editado.setInstitucion(instituciones.get(editado.getInstitucion().getCodigo()));
        }
        trabajoDAO.actualizar(editado);
        trabajos.set(trabajos.indexOf(original), editado);
    }

    /** Avanza el trabajo al siguiente estado del orden definido. */
    public void avanzarEstado(TrabajoDigitalizacion trabajo) throws ValidacionException, AccesoDatosException {
        EstadoTrabajo siguiente = trabajo.getEstado().siguiente();
        if (siguiente == null) {
            throw new ValidacionException("El trabajo " + trabajo.getCodigo() + " ya está en el último estado ("
                    + trabajo.getEstado() + ").");
        }
        trabajoDAO.actualizarEstado(trabajo.getCodigo(), siguiente);
        trabajo.avanzarEstado();
    }

    /** RF5: elimina el trabajo (la confirmacion la pide el controlador). */
    public void eliminar(TrabajoDigitalizacion trabajo) throws ValidacionException, AccesoDatosException {
        if (ConfigVariante.aplica(Regla.R1) && trabajo.getEstado().esUltimo()) {
            throw new ValidacionException("El trabajo está " + trabajo.getEstado()
                    + " y no puede eliminarse (regla R1).");
        }
        trabajoDAO.eliminar(trabajo.getCodigo());
        Iterator<TrabajoDigitalizacion> it = trabajos.iterator();
        while (it.hasNext()) {
            if (it.next().getCodigo().equals(trabajo.getCodigo())) {
                it.remove();
                break;
            }
        }
    }

    public void registrarInstitucion(Institucion institucion) throws ValidacionException, AccesoDatosException {
        if (instituciones.containsKey(institucion.getCodigo())) {
            throw new ValidacionException("Ya existe una institución con el código " + institucion.getCodigo()
                    + ". Selecciónela de la lista o use otro código.");
        }
        for (Institucion i : instituciones.values()) {
            if (i.getNombre().equalsIgnoreCase(institucion.getNombre())) {
                throw new ValidacionException("Ya existe una institución llamada \"" + i.getNombre()
                        + "\" (" + i.getCodigo() + "). Selecciónela de la lista.");
            }
        }
        institucionDAO.insertar(institucion);
        instituciones.put(institucion.getCodigo(), institucion);
    }

    // =========================================================== reglas de variante

    /** R2: maximo de trabajos por institucion. */
    private void validarLimiteInstitucion(Institucion institucion) throws ValidacionException {
        if (ConfigVariante.aplica(Regla.R2)
                && contarPorInstitucion(institucion) >= ConfigVariante.MAX_TRABAJOS_POR_INSTITUCION) {
            throw new ValidacionException("La institución " + institucion.getNombre() + " ya tiene "
                    + ConfigVariante.MAX_TRABAJOS_POR_INSTITUCION
                    + " trabajos, que es el máximo permitido (regla R2).");
        }
    }

    /** R3: capacidad de trabajos activos por tipo. */
    private void validarCapacidadTipo(String tipo) throws ValidacionException {
        if (ConfigVariante.aplica(Regla.R3)
                && contarActivosPorTipo(tipo) >= ConfigVariante.CAPACIDAD_ACTIVOS_POR_TIPO) {
            throw new ValidacionException("Ya hay " + ConfigVariante.CAPACIDAD_ACTIVOS_POR_TIPO
                    + " trabajos activos de tipo " + tipo + ", que es la capacidad máxima (regla R3). "
                    + "Cierre alguno antes de registrar otro.");
        }
    }

    private TrabajoDigitalizacion buscarPorCodigo(String codigo) {
        for (TrabajoDigitalizacion t : trabajos) {
            if (t.getCodigo().equals(codigo)) {
                return t;
            }
        }
        return null;
    }
}
