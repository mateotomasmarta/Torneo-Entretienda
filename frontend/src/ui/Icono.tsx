/** Ícono de Material Symbols (los mismos nombres que en los exports de Stitch: "search", "local_fire_department"...). */
export function Icono({ nombre, relleno = false, className = '' }: { nombre: string; relleno?: boolean; className?: string }) {
  return (
    <span aria-hidden="true" className={`icono ${relleno ? 'icono-relleno' : ''} ${className}`}>
      {nombre}
    </span>
  )
}
