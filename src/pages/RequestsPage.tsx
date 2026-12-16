import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { requestsApi, unitsApi } from '../services/http/nexumApi';
import type {
  EstadoSolicitud,
  NuevaSolicitud,
  Solicitud,
  Unidad,
} from '../types/domain';
import { useAuth } from '../features/auth/useAuth';
import styles from './RequestsPage.module.css';

const ESTADOS: Record<EstadoSolicitud, string> = {
  PENDIENTE: 'Pendiente',
  APROBADA: 'Aprobada',
  RECHAZADA: 'Rechazada',
  CANCELADA: 'Cancelada',
  ENTREGADA: 'Entregada',
  DEVUELTA: 'Devuelta',
};

function formatDate(value: string) {
  return new Date(value).toLocaleString('es-EC', {
    dateStyle: 'medium',
    timeStyle: 'short',
  });
}

function localDateTime() {
  const date = new Date();
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
  return date.toISOString().slice(0, 16);
}

export function RequestsPage() {
  const { user } = useAuth();
  const isLaboratorista = user?.role === 'LABORATORISTA';

  const [units, setUnits] = useState<Unidad[]>([]);
  const [requests, setRequests] = useState<Solicitud[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [unidadId, setUnidadId] = useState('');
  const [inicio, setInicio] = useState('');
  const [fin, setFin] = useState('');
  const [motivo, setMotivo] = useState('');

  const loadData = useCallback(async () => {
    setError('');

    const [unitsResult, requestsResult] = await Promise.all([
      unitsApi.list(),
      isLaboratorista ? requestsApi.all() : requestsApi.mine(),
    ]);

    if (!unitsResult.ok) {
      setError(unitsResult.error.message);
      setLoading(false);
      return;
    }

    if (!requestsResult.ok) {
      setError(requestsResult.error.message);
      setLoading(false);
      return;
    }

    setUnits(unitsResult.value);
    setRequests(requestsResult.value);
    setLoading(false);
  }, [isLaboratorista]);

 useEffect(() => {
  void Promise.resolve().then(() => loadData());
}, [loadData]);

  async function handleRefresh() {
    setLoading(true);
    await loadData();
  }

  async function handleCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError('');
    setSuccess('');

    if (!unidadId || !inicio || !fin) {
      setError('Completa el equipo y el periodo solicitado.');
      return;
    }

    if (new Date(fin) <= new Date(inicio)) {
      setError('La fecha de fin debe ser posterior a la fecha de inicio.');
      return;
    }

    setSaving(true);

    const selectedUnit = Number(unidadId);
    const availability = await unitsApi.availability(
      selectedUnit,
      inicio,
      fin,
    );

    if (!availability.ok) {
      setError(availability.error.message);
      setSaving(false);
      return;
    }

    if (!availability.value) {
      setError('El equipo no está disponible durante ese periodo.');
      setSaving(false);
      return;
    }

    const data: NuevaSolicitud = {
      unidadId: selectedUnit,
      inicio,
      fin,
      motivo: motivo.trim(),
    };

    const result = await requestsApi.create(data);

    if (!result.ok) {
      setError(result.error.message);
      setSaving(false);
      return;
    }

    setSuccess('Tu solicitud fue registrada correctamente.');
    setUnidadId('');
    setInicio('');
    setFin('');
    setMotivo('');

    await loadData();
    setSaving(false);
  }

  async function handleAction(
    id: number,
    action: 'aprobar' | 'rechazar' | 'entregar' | 'devolver' | 'cancelar',
  ) {
    setError('');
    setSuccess('');
    setSaving(true);

    const result = await requestsApi.act(id, action);

    if (!result.ok) {
      setError(result.error.message);
      setSaving(false);
      return;
    }

    setSuccess('La solicitud se actualizó correctamente.');
    await loadData();
    setSaving(false);
  }

  function renderActions(request: Solicitud) {
    if (isLaboratorista) {
      if (request.estado === 'PENDIENTE') {
        return (
          <>
            <button
              className={styles.approveButton}
              disabled={saving}
              onClick={() => void handleAction(request.id, 'aprobar')}
            >
              Aprobar
            </button>
            <button
              className={styles.rejectButton}
              disabled={saving}
              onClick={() => void handleAction(request.id, 'rechazar')}
            >
              Rechazar
            </button>
          </>
        );
      }

      if (request.estado === 'APROBADA') {
        return (
          <button
            className={styles.approveButton}
            disabled={saving}
            onClick={() => void handleAction(request.id, 'entregar')}
          >
            Registrar entrega
          </button>
        );
      }

      if (request.estado === 'ENTREGADA') {
        return (
          <button
            className={styles.approveButton}
            disabled={saving}
            onClick={() => void handleAction(request.id, 'devolver')}
          >
            Registrar devolución
          </button>
        );
      }
    } else if (
      request.estado === 'PENDIENTE' ||
      request.estado === 'APROBADA'
    ) {
      return (
        <button
          className={styles.rejectButton}
          disabled={saving}
          onClick={() => void handleAction(request.id, 'cancelar')}
        >
          Cancelar
        </button>
      );
    }

    return <span className={styles.noAction}>Sin acciones</span>;
  }

  return (
    <section className={styles.page}>
      <header className={styles.header}>
        <div>
          <span className={styles.eyebrow}>GESTIÓN DE PRÉSTAMOS</span>
          <h1>{isLaboratorista ? 'Solicitudes recibidas' : 'Mis solicitudes'}</h1>
          <p>
            {isLaboratorista
              ? 'Administra las solicitudes de préstamo de equipos tecnológicos.'
              : 'Solicita equipos y consulta el estado de tus préstamos.'}
          </p>
        </div>

        <button
          className={styles.refreshButton}
          onClick={() => void handleRefresh()}
          disabled={loading}
        >
          Actualizar
        </button>
      </header>

      {error && <div className={styles.error}>{error}</div>}
      {success && <div className={styles.success}>{success}</div>}

      {!isLaboratorista && (
        <form className={styles.form} onSubmit={handleCreate}>
          <div className={styles.formHeading}>
            <div>
              <span className={styles.eyebrow}>NUEVA RESERVA</span>
              <h2>Solicitar un equipo</h2>
            </div>
          </div>

          <div className={styles.formGrid}>
            <label>
              Equipo tecnológico
              <select
                value={unidadId}
                onChange={(event) => setUnidadId(event.target.value)}
                required
              >
                <option value="">Selecciona un equipo</option>
                {units
                  .filter((unit) => unit.estado === 'ACTIVA')
                  .map((unit) => (
                    <option key={unit.id} value={unit.id}>
                      {unit.codigo} — {unit.nombre}
                    </option>
                  ))}
              </select>
            </label>

            <label>
              Fecha y hora de inicio
              <input
                type="datetime-local"
                min={localDateTime()}
                value={inicio}
                onChange={(event) => setInicio(event.target.value)}
                required
              />
            </label>

            <label>
              Fecha y hora de finalización
              <input
                type="datetime-local"
                min={inicio || localDateTime()}
                value={fin}
                onChange={(event) => setFin(event.target.value)}
                required
              />
            </label>

            <label className={styles.fullWidth}>
              Motivo de la solicitud
              <textarea
                value={motivo}
                onChange={(event) => setMotivo(event.target.value)}
                placeholder="Describe brevemente para qué necesitas el equipo..."
                rows={3}
              />
            </label>
          </div>

          <button className={styles.submitButton} type="submit" disabled={saving}>
            {saving ? 'Procesando...' : 'Enviar solicitud'}
          </button>
        </form>
      )}

      <section className={styles.listSection}>
        <div className={styles.listHeading}>
          <div>
            <span className={styles.eyebrow}>REGISTRO</span>
            <h2>{isLaboratorista ? 'Todas las solicitudes' : 'Historial de solicitudes'}</h2>
          </div>
          <span className={styles.counter}>{requests.length} registros</span>
        </div>

        {loading ? (
          <p className={styles.empty}>Cargando solicitudes...</p>
        ) : requests.length === 0 ? (
          <p className={styles.empty}>
            {isLaboratorista
              ? 'Todavía no hay solicitudes registradas.'
              : 'Todavía no has realizado ninguna solicitud.'}
          </p>
        ) : (
          <div className={styles.tableWrapper}>
            <table className={styles.table}>
              <thead>
                <tr>
                  <th>Equipo</th>
                  {isLaboratorista && <th>Solicitante ID</th>}
                  <th>Inicio</th>
                  <th>Fin</th>
                  <th>Motivo</th>
                  <th>Estado</th>
                  <th>Acciones</th>
                </tr>
              </thead>
              <tbody>
                {requests.map((request) => {
                  const unit = units.find(
                    (item) => item.id === request.unidadId,
                  );

                  return (
                    <tr key={request.id}>
                      <td>
                        <strong>{unit?.codigo ?? `Unidad ${request.unidadId}`}</strong>
                        <small>{unit?.nombre ?? 'Equipo registrado'}</small>
                      </td>
                      {isLaboratorista && (
                        <td>{request.solicitanteId}</td>
                      )}
                      <td>{formatDate(request.inicio)}</td>
                      <td>{formatDate(request.fin)}</td>
                      <td>{request.motivo || '—'}</td>
                      <td>
                        <span
                          className={`${styles.status} ${styles[request.estado]}`}
                        >
                          {ESTADOS[request.estado]}
                        </span>
                      </td>
                      <td>
                        <div className={styles.actions}>
                          {renderActions(request)}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </section>
  );
}