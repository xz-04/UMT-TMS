import { useRef, useState } from 'react'

const GAP = 12

// Lets a fixed element be dragged; on release it slides to the nearest side
export function useDrag() {
  const [pos, setPos] = useState(null)
  const drag = useRef(null)
  const moved = useRef(false)

  const at = e => ({
    left: Math.max(0, Math.min(e.clientX - drag.current.dx, window.innerWidth - drag.current.w)),
    top: Math.max(0, Math.min(e.clientY - drag.current.dy, window.innerHeight - drag.current.h)),
  })

  function release(e) {
    if (drag.current && moved.current) {
      const { left, top } = at(e)
      const onRight = left + drag.current.w / 2 > window.innerWidth / 2
      // 100vw is clamped by place() to the right edge, even after a window resize
      setPos({ x: onRight ? '100vw' : `${GAP}px`, y: top, dragging: false })
    }
    drag.current = null
  }

  const handlers = {
    onPointerDown(e) {
      const button = e.target.closest('button')
      if (button && button !== e.currentTarget) return // e.g. the Close button
      const box = (e.currentTarget.closest('.chat') ?? e.currentTarget).getBoundingClientRect()
      drag.current = { dx: e.clientX - box.left, dy: e.clientY - box.top, x: e.clientX, y: e.clientY, w: box.width, h: box.height }
      moved.current = false
      e.currentTarget.setPointerCapture(e.pointerId)
    },
    onPointerMove(e) {
      const d = drag.current
      if (!d) return
      if (Math.abs(e.clientX - d.x) + Math.abs(e.clientY - d.y) > 4) moved.current = true
      if (!moved.current) return
      const { left, top } = at(e)
      setPos({ x: `${left}px`, y: top, dragging: true })
    },
    onPointerUp: release,
    onPointerCancel: release,
  }

  // Keeps an element of the given size on screen
  const place = (width, height) => pos && {
    left: `max(0px, min(${pos.x}, 100vw - ${width} - ${GAP}px))`,
    top: `max(0px, min(${pos.y}px, 100vh - ${height}))`,
    right: 'auto',
    bottom: 'auto',
    transition: pos.dragging ? 'none' : 'left 0.25s ease, top 0.25s ease',
  }

  return { handlers, moved, place }
}
