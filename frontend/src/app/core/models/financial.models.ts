export type ModalidadPrecio = 'FIJO' | 'UNIDAD' | 'METRO' | 'COTIZACION';
export type EstadoCotizacion = 'ENVIADA' | 'ACEPTADA' | 'RECHAZADA' | 'VENCIDA' | 'REEMPLAZADA';
export type TipoPago = 'VISITA' | 'ADELANTO' | 'SALDO' | 'TOTAL';
export type MetodoPagoSimulado = 'YAPE_SIMULADO' | 'TARJETA_SIMULADA' | 'TRANSFERENCIA_SIMULADA';

export interface CrearCotizacionRequest {
  solicitudId: number;
  clienteId: number;
  clienteAuthUserId: number;
  tecnicoId?: number | null;
  modalidadPrecio: ModalidadPrecio;
  descripcion: string;
  cantidad?: number | null;
  unidad?: string | null;
  precioUnitario?: number | null;
  manoObra?: number | null;
  materiales?: number | null;
  tarifaVisita?: number | null;
  descuento?: number | null;
  requiereVisita: boolean;
  moneda: string;
  vigenteHasta: string;
}

export interface Cotizacion {
  id: number;
  solicitudId: number;
  clienteId: number;
  clienteAuthUserId: number;
  tecnicoId?: number | null;
  trabajadorAuthUserId: number;
  modalidadPrecio: ModalidadPrecio;
  descripcion: string;
  cantidad?: number | null;
  unidad?: string | null;
  precioUnitario: number;
  manoObra: number;
  materiales: number;
  tarifaVisita: number;
  descuento: number;
  subtotal: number;
  total: number;
  moneda: string;
  requiereVisita: boolean;
  version: number;
  estado: EstadoCotizacion;
  vigenteHasta: string;
  aceptadaAt?: string | null;
  createdAt: string;
  updatedAt?: string | null;
}

export interface CrearPagoRequest {
  solicitudId: number;
  clienteId: number;
  tecnicoId?: number | null;
  cotizacionId?: number | null;
  monto: number;
  metodo: MetodoPagoSimulado;
  idempotencyKey: string;
  tipoPago: TipoPago;
  referenciaMetodo: string;
  titularMetodo?: string | null;
  tipoComprobante: 'BOLETA' | 'FACTURA';
  tipoDocumento: 'DNI' | 'RUC';
  numeroDocumento: string;
  nombreReceptor: string;
  direccionReceptor?: string | null;
  emailReceptor?: string | null;
}

export interface Pago {
  id: number;
  solicitudId: number;
  clienteId: number;
  clienteAuthUserId: number;
  tecnicoId?: number | null;
  tecnicoAuthUserId?: number | null;
  trabajadorAuthUserId?: number | null;
  cotizacionId?: number | null;
  idempotencyKey: string;
  tipoPago: TipoPago;
  monto: number;
  comision: number;
  neto: number;
  costoPasarela: number;
  moneda: string;
  metodo: string;
  referenciaMetodo?: string | null;
  titularMetodo?: string | null;
  estado: string;
  createdAt: string;
  liberacionProgramadaAt?: string | null;
  liquidadoAt?: string | null;
  clienteConfirmoAt?: string | null;
  numeroOperacionDesembolso?: string | null;
  comprobanteDesembolsoUrl?: string | null;
  observacionDesembolso?: string | null;
  tecnicoNombre?: string | null;
  cuentaDesembolso?: CuentaDesembolso | null;
  comprobanteDisponible: boolean;
}

export interface ComprobanteDesembolso {
  codigo: string;
  pagoId: number;
  solicitudId: number;
  tecnicoId: number;
  tecnicoNombre: string;
  metodoDestino: string;
  destino: string;
  titular: string;
  monto: number;
  moneda: string;
  numeroOperacion: string;
  trabajadorAuthUserId: number;
  observacion?: string | null;
  emitidoAt: string;
}

export interface CuentaDesembolsoRequest {
  tecnicoId: number;
  metodo: 'YAPE' | 'CUENTA_BANCARIA';
  titular: string;
  tipoDocumento: 'DNI' | 'CE';
  numeroDocumento: string;
  telefonoYape?: string | null;
  banco?: string | null;
  numeroCuenta?: string | null;
  cci?: string | null;
}

export interface CuentaDesembolso extends CuentaDesembolsoRequest {
  id: number;
  estado: string;
  updatedAt?: string | null;
}

export interface ComprobantePago {
  id: number;
  pagoId: number;
  tipo: 'BOLETA' | 'FACTURA';
  serie: string;
  numero: string;
  tipoDocumento: string;
  numeroDocumento: string;
  nombreReceptor: string;
  direccionReceptor?: string | null;
  emailReceptor?: string | null;
  moneda: string;
  total: number;
  estado: string;
  emitidoAt: string;
}

export interface IdentidadDni {
  numeroDocumento: string;
  nombres: string;
  apellidoPaterno: string;
  apellidoMaterno: string;
  nombreCompleto: string;
  proveedor: string;
}
