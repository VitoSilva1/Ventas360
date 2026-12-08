# Ventas360 en GCP (demo de la EFT)

El repositorio sigue siendo un monorepo. El proyecto GCP usa Compute Engine para el stack de Docker Compose; durante la demo, RabbitMQ y Kafka quedan dentro de la red Docker. La VM debe tener memoria y espacio suficientes; no se crean recursos por ejecutar los scripts de este repositorio.

## Verificación de la VM y grabación

- Mantén PostgreSQL en su volumen existente y no ejecutes `down -v` en el entorno compartido.
- Caddy sirve el frontend por HTTPS. En la VM verás Angular en `127.0.0.1:4200` y el Gateway de Spring en `127.0.0.1:8080`.
- Para abrir las consolas en tu Mac sin publicar contraseñas ni puertos, usa un túnel:

```sh
gcloud compute ssh ventas360 --project=ventas360 --zone=southamerica-west1-a \
  --tunnel-through-iap -- -N -L 15672:127.0.0.1:15672 -L 8090:127.0.0.1:8090
```

Usa una identidad de prueba autorizada en el cliente OAuth del proyecto; no agregues cuentas reales al video ni publiques credenciales.

## API Gateway administrado (configuración aparte)

`render_openapi.py` genera la especificación permitida para el **ID token de Google** que el frontend ya envía. No usa Client Secret. El Gateway de Spring valida el mismo token; el origen HTTPS sigue siendo accesible y protegido por Spring, por lo que esta guía no afirma que únicamente se pueda llegar al origen desde Google API Gateway. Los endpoints de mutación de los administradores de brokers no forman parte de la API pública administrada.

1. En Caddy prepara `handle_path /_eft_backend/* { reverse_proxy 127.0.0.1:8080 }`. Comprueba que `/_eft_backend/actuator/health` responde 200 y `/_eft_backend/products` devuelve 401 sin sesión.
2. Genera el documento con el origen HTTPS y el **ID público** del cliente OAuth configurado para Angular. No subas el documento generado al repositorio.

```sh
python3 deploy/gcp/render_openapi.py --origin https://TU-HOST \
  --client-id TU_CLIENT_ID.apps.googleusercontent.com --output /tmp/ventas360-openapi.json
```

3. Crea la configuración y el Gateway en Google Cloud, usando una región admitida (por ejemplo `us-east1`). Verifica `/actuator/health` y `/products`, antes de usar su hostname en la ruta de frontend. Configura Caddy con `handle_path /api/*` hacia ese hostname, reemplazando el encabezado Host por el hostname del Gateway. La ruta `/_eft_backend/*` sigue apuntando al Gateway de Spring; usar `/api/*` para el origen formaría un bucle.
4. Prueba con un navegador que Angular use la ruta `/api/` del mismo sitio y que el login opere con una cuenta de prueba; no des por validado este paso por el solo hecho de que el build termine.

Google Identity Services no equivale a un tenant de Identity Platform. Migrar al tenant exige configurar el proveedor y la cuenta de prueba, cambiar el inicio de sesión y validar el nuevo emisor y tenant tanto en el Gateway como en la aplicación antes de quitar el flujo actual.
