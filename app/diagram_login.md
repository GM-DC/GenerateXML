meta:
  title: Login
  createdAt: 2026-01-27T00:00:00Z
  source: markdown
  mode: strict

diagram:
  type: flowchart
  layout:
    direction: TB
    gridSize: 10
    spacing:
      x: 80
      y: 60
      containerPadding: 20
    node:
      width: 180
      height: 60
      minWidth: 120
      minHeight: 40
    edge:
      style: orthogonal

styles: {}

containers: []

nodes:
  - id: N1
    label: Inicio
    style: header
    containerId: null
    kind: start_end
    data: {}
    hints: {}
  - id: N2
    label: Validar credenciales
    style: default
    containerId: null
    kind: process
    data: {}
    hints: {}
  - id: N3
    label: ¿Correctas?
    style: warning
    containerId: null
    kind: decision
    data: {}
    hints: {}
  - id: N4
    label: Éxito
    style: success
    containerId: null
    kind: process
    data: {}
    hints: {}
  - id: N5
    label: Error
    style: error
    containerId: null
    kind: process
    data: {}
    hints: {}

edges:
  - id: E1
    from: N1
    to: N2
    label: null
    style: default
    kind: directed
    hints: {}
  - id: E2
    from: N2
    to: N3
    label: null
    style: default
    kind: directed
    hints: {}
  - id: E3
    from: N3
    to: N4
    label: Sí
    style: default
    kind: directed
    hints: {}
  - id: E4
    from: N3
    to: N5
    label: No
    style: default
    kind: directed
    hints: {}
