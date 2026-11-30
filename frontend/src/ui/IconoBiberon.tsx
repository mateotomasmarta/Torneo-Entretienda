/** Biberón (Material Symbols no tiene uno). Toma el color del texto, como los demás íconos. */
export function IconoBiberon({ className = '' }: { className?: string }) {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="currentColor" className={`inline-block w-[22px] h-[22px] ${className}`}>
      {/* tetina */}
      <path d="M10.5 2.5c0-.83.67-1.5 1.5-1.5s1.5.67 1.5 1.5V4h-3V2.5z" />
      <path d="M9.5 4h5c.55 0 1 .45 1 1v1.5h-7V5c0-.55.45-1 1-1z" />
      {/* rosca */}
      <rect x="7.5" y="6.5" width="9" height="2.5" rx="0.75" />
      {/* cuerpo con las marcas de medida */}
      <path fillRule="evenodd"
        d="M8.5 9.5h7c.55 0 1 .45 1 1V21c0 1.1-.9 2-2 2h-5c-1.1 0-2-.9-2-2V10.5c0-.55.45-1 1-1zm1 3v1.25h3V12.5h-3zm0 3v1.25h2V15.5h-2zm0 3v1.25h3V18.5h-3z" />
    </svg>
  )
}
