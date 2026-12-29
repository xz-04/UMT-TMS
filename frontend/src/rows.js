// Props for a table row that is selected by click or keyboard (up, down, Enter)
export function rowProps(onSelect) {
  return {
    className: 'clickable',
    tabIndex: 0,
    onClick: onSelect,
    onKeyDown(e) {
      if (e.target !== e.currentTarget) return // a button inside the row
      const row = e.currentTarget
      if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
        e.preventDefault()
        ;(e.key === 'ArrowDown' ? row.nextElementSibling : row.previousElementSibling)?.focus()
      } else if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault()
        onSelect()
      }
    },
  }
}
