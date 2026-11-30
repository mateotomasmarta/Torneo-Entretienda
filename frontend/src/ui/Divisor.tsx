/** Divisor de sección de DESIGN.md: rombo central (◆) entre dos líneas metálicas. */
export function Divisor({ className = '' }: { className?: string }) {
  return (
    <div aria-hidden="true" className={`flex items-center gap-space-sm text-outline-variant ${className}`}>
      <span className="h-px flex-1 bg-outline-variant/60" />
      <span className="text-[10px]">◆</span>
      <span className="h-px flex-1 bg-outline-variant/60" />
    </div>
  )
}
