# Ferretería Los Maestros — Frontend

## Requisitos
- Node.js 18 o superior (recomendado una versión LTS actual)
- npm

## Ejecutar en local
1. Abre la carpeta raíz `ferreteria-los-maestros` en Visual Studio Code.
2. Desde una terminal en la raíz, entra a `frontend`:

```bash
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

3. Abre la dirección local que muestra Vite (normalmente `http://localhost:5173`).

Los comandos de pruebas y compilación también se ejecutan desde `frontend`.

## Pruebas
```bash
npm test
```
Para ejecutar las pruebas una sola vez:
```bash
npm run test:run
```

## Compilar
```bash
npm run build
npm run preview
```

s
