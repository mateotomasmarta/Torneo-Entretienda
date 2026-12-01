// Clases compartidas del panel admin.

/** Input/select de DESIGN.md: fondo #0a0a0c, borde #27272a y foco dorado. */
export function claseCampo(extra = '') {
  return `w-full bg-[#0a0a0c] border border-[#27272a] text-on-surface placeholder:text-outline font-body-md text-body-md px-3 py-2.5 outline-none focus:border-oro ${extra}`
}
