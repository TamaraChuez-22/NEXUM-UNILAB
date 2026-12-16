
import { useCallback, useEffect, useMemo, useState } from 'react';
import type { FormEvent } from 'react';
import { useAuth } from '../features/auth/useAuth';
import { unitsApi } from '../services/http/nexumApi';
import type {
  EdicionUnidad,
  NuevaUnidad,
  Unidad,
} from '../types/domain';
import styles from './CatalogPage.module.css';

const EMPTY_FORM: NuevaUnidad = {
  codigo: '',
  nombre: '',
  descripcion: '',
};

export function CatalogPage() {
  const { user } = useAuth();
  const isLab = user?.role === 'LABORATORISTA';

  const [units, setUnits] = useState<Unidad[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [search, setSearch] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState<NuevaUnidad>(EMPTY_FORM);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editForm, setEditForm] = useState<EdicionUnidad>({
    nombre: '',
    descripcion: '',
  });

  const loadUnits = useCallback(async () => {
    const result = await unitsApi.list();

    if (result.ok) {
      setUnits(result.value);
      setError(null);
    } else {
      setError(result.error.message);
    }
  }, []);

  // Carga inicial: el estado cambia dentro de la resolución asíncrona.
  useEffect(() => {
    let active = true;

    async function initialLoad() {
      const result = await unitsApi.list();

      if (!active) return;

      if (result.ok) {
        setUnits(result.value);
        setError(null);
      } else {
        setError(result.error.message);
      }

      setLoading(false);
    }

    void initialLoad();

    return () => {
      active = false;
    };
  }, []);

  const filteredUnits = useMemo(() => {
    const term = search.trim().toLocaleLowerCase();

    if (!term) return units;

    return units.filter((unit) =>
      `${unit.codigo} ${unit.nombre} ${unit.descripcion ?? ''} ${unit.estado}`
        .toLocaleLowerCase()
        .includes(term),
    );
  }, [units, search]);

  async function handleRefresh() {
    setLoading(true);
    await loadUnits();
    setLoading(false);
  }

  async function handleCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!isLab || saving) return;

    setSaving(true);
    setError(null);
    setNotice(null);

    const result = await unitsApi.create({
      codigo: form.codigo.trim(),
      nombre: form.nombre.trim(),
      descripcion: form.descripcion.trim(),
    });

    if (result.ok) {
      setForm(EMPTY_FORM);
      setShowForm(false);
      setNotice('Unidad registrada correctamente.');
      await loadUnits();
    } else {
      setError(result.error.message);
    }

    setSaving(false);
  }

  function startEditing(unit: Unidad) {
    setEditingId(unit.id);
    setEditForm({
      nombre: unit.nombre,
      descripcion: unit.descripcion ?? '',
    });
    setError(null);
    setNotice(null);
  }

  async function handleUpdate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!isLab || editingId === null || saving) return;

    setSaving(true);
    setError(null);
    setNotice(null);

    const result = await unitsApi.update(editingId, {
      nombre: editForm.nombre.trim(),
      descripcion: editForm.descripcion.trim(),
    });

    if (result.ok) {
      setEditingId(null);
      setNotice('Unidad actualizada correctamente.');
      await loadUnits();
    } else {
      setError(result.error.message);
    }

    setSaving(false);
  }

  async function handleStatusChange(unit: Unidad) {
    if (!isLab || saving) return;

    setSaving(true);
    setError(null);
    setNotice(null);

    const action =
      unit.estado === 'ACTIVA'
        ? unitsApi.deactivate
        : unitsApi.activate;

    const result = await action(unit.id);

    if (result.ok) {
      setNotice(
        unit.estado === 'ACTIVA'
          ? 'Unidad desactivada correctamente.'
          : 'Unidad activada correctamente.',
      );
      await loadUnits();
    } else {
      setError(result.error.message);
    }

    setSaving(false);
  }

  return (
    <section className={styles.page} aria-labelledby="catalog-title">
      <header className={styles.heading}>
        <div>
          <p className={styles.eyebrow}>INVENTARIO TECNOLÓGICO</p>
          <h1 id="catalog-title" className={styles.title}>
            Catálogo de equipos
          </h1>
          <p className={styles.subtitle}>
            Consulta las unidades tecnológicas registradas en NEXUM UNILAB.
          </p>
        </div>

        {isLab && (
          <button
            type="button"
            className={styles.primaryButton}
            onClick={() => {
              setShowForm((current) => !current);
              setEditingId(null);
              setError(null);
              setNotice(null);
            }}
          >
            {showForm ? 'Cerrar formulario' : '+ Registrar equipo'}
          </button>
        )}
      </header>

      <div className={styles.toolbar}>
        <label className={styles.searchLabel} htmlFor="catalog-search">
          Buscar equipo
          <input
            id="catalog-search"
            className={styles.searchInput}
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Código, nombre o descripción..."
          />
        </label>

        <button
          type="button"
          className={styles.secondaryButton}
          onClick={() => void handleRefresh()}
          disabled={loading}
        >
          Actualizar
        </button>
      </div>

      {error && <p className={styles.error} role="alert">{error}</p>}
      {notice && <p className={styles.notice} role="status">{notice}</p>}

      {isLab && showForm && (
        <form className={styles.form} onSubmit={handleCreate}>
          <h2>Registrar nueva unidad</h2>

          <div className={styles.formGrid}>
            <label>
              Código
              <input
                required
                maxLength={50}
                value={form.codigo}
                onChange={(event) =>
                  setForm({ ...form, codigo: event.target.value })
                }
                placeholder="Ej. LAP-001"
              />
            </label>

            <label>
              Nombre
              <input
                required
                maxLength={120}
                value={form.nombre}
                onChange={(event) =>
                  setForm({ ...form, nombre: event.target.value })
                }
                placeholder="Ej. Laptop Lenovo"
              />
            </label>

            <label className={styles.fullWidth}>
              Descripción
              <textarea
                maxLength={500}
                value={form.descripcion}
                onChange={(event) =>
                  setForm({ ...form, descripcion: event.target.value })
                }
                placeholder="Características o detalles del equipo"
                rows={3}
              />
            </label>
          </div>

          <div className={styles.formActions}>
            <button className={styles.primaryButton} disabled={saving}>
              {saving ? 'Guardando...' : 'Guardar unidad'}
            </button>

            <button
              type="button"
              className={styles.secondaryButton}
              onClick={() => setShowForm(false)}
              disabled={saving}
            >
              Cancelar
            </button>
          </div>
        </form>
      )}

      <div className={styles.summary}>
        <span>{filteredUnits.length} unidades encontradas</span>
        <span>
          {units.filter((unit) => unit.estado === 'ACTIVA').length} activas
        </span>
      </div>

      {loading ? (
        <div className={styles.empty}>Cargando catálogo...</div>
      ) : filteredUnits.length === 0 ? (
        <div className={styles.empty}>
          {units.length === 0
            ? 'Todavía no hay unidades registradas.'
            : 'No se encontraron equipos con esa búsqueda.'}
        </div>
      ) : (
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>Código</th>
                <th>Equipo</th>
                <th>Descripción</th>
                <th>Estado</th>
                {isLab && <th>Acciones</th>}
              </tr>
            </thead>

            <tbody>
              {filteredUnits.map((unit) => (
                <tr key={unit.id}>
                  <td className={styles.code}>{unit.codigo}</td>

                  <td>
                    {editingId === unit.id ? (
                      <form
                        onSubmit={handleUpdate}
                        className={styles.inlineForm}
                      >
                        <input
                          required
                          value={editForm.nombre}
                          onChange={(event) =>
                            setEditForm({
                              ...editForm,
                              nombre: event.target.value,
                            })
                          }
                          aria-label="Nombre del equipo"
                        />

                        <textarea
                          value={editForm.descripcion}
                          onChange={(event) =>
                            setEditForm({
                              ...editForm,
                              descripcion: event.target.value,
                            })
                          }
                          aria-label="Descripción del equipo"
                          rows={2}
                        />

                        <button
                          className={styles.primaryButton}
                          disabled={saving}
                        >
                          Guardar
                        </button>

                        <button
                          type="button"
                          className={styles.secondaryButton}
                          onClick={() => setEditingId(null)}
                          disabled={saving}
                        >
                          Cancelar
                        </button>
                      </form>
                    ) : (
                      <strong>{unit.nombre}</strong>
                    )}
                  </td>

                  <td>{unit.descripcion || 'Sin descripción'}</td>

                  <td>
                    <span
                      className={
                        unit.estado === 'ACTIVA'
                          ? styles.activeStatus
                          : styles.inactiveStatus
                      }
                    >
                      {unit.estado === 'ACTIVA'
                        ? 'Activa'
                        : 'Fuera de servicio'}
                    </span>
                  </td>

                  {isLab && (
                    <td>
                      <div className={styles.actions}>
                        {editingId !== unit.id && (
                          <button
                            type="button"
                            className={styles.textButton}
                            onClick={() => startEditing(unit)}
                          >
                            Editar
                          </button>
                        )}

                        <button
                          type="button"
                          className={styles.textButton}
                          onClick={() => void handleStatusChange(unit)}
                          disabled={saving}
                        >
                          {unit.estado === 'ACTIVA'
                            ? 'Desactivar'
                            : 'Activar'}
                        </button>
                      </div>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
