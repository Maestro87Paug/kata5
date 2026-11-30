# Kata 5 · Balanceo de Fibonacci con NGINX y Consul

El cliente consulta dos versiones de Fibonacci a través de NGINX. Ambas calculan la misma serie. Cada petición devuelve un array JSON y la cabecera `X-Node` identifica la réplica que la atendió. Se admiten entre 0 y 47 términos, desde la lista vacía hasta el último término representable con un `int`. Un valor fuera de rango, ausente o no entero devuelve HTTP 400.

| Ruta pública (GET) | Upstream NGINX | Servicio en Consul | Réplicas iniciales |
| --- | --- | --- | --- |
| `/api/v1/fibonacci/?n=7` | `fibonacci_v1` | `fibonacci-v1` | `r3-v1-a`, `r3-v1-b` |
| `/api/v2/fibonacci/?n=7` | `fibonacci_v2` | `fibonacci-v2` | `r3-v2-a`, `r3-v2-b` |

## Compilar y ejecutar

Desde la raíz de `kata5`, con JDK 25, Maven 3.9 y Docker con Compose v2 y contenedores Linux:

```sh
mvn -f fibonacci-service/pom.xml package
mvn -f fibonacci-client/pom.xml package
cd load-balancer
docker compose up -d --wait
java -jar ../fibonacci-client/target/fibonacci-client-1.0.jar
```

El cliente imprime versión, nodo y resultado hasta pulsar Ctrl+C. La primera resolución puede tardar unos segundos. Desde otra terminal se puede consultar una ruta con `curl -i "http://localhost:8080/api/v1/fibonacci/?n=7"`. El cuerpo esperado es `[0,1,1,2,3,5,8]`.

## Componentes

- `fibonacci-service` contiene el arranque (`Main`), los endpoints HTTP (`Webservice`, Javalin 7.2.4) y el registro de cada instancia (`ConsulRegistry`). Gson 2.14.0 serializa la respuesta y los datos de registro.
- `fibonacci-client` contiene el cliente Java que envía el mismo valor de `n` a las dos rutas en cada vuelta.
- `load-balancer` contiene el despliegue Compose, la configuración NGINX y las consultas de salud. En la red privada, cada JVM Temurin 25 escucha en su propia IP, puerto 8081. Al arrancar anuncia esa dirección a Consul 1.21.5 con un chequeo HTTP a `/health` cada 2 s.
- NGINX 1.28.0 publica el puerto 8080 del equipo y descubre destinos por DNS SRV en `consul:8600`. Cada upstream actualiza su zona compartida con una caché DNS de 2 s. La interfaz y la API de Consul están disponibles en http://localhost:8500.

## Verificar el reparto, la baja y el alta

Desde `load-balancer`, con el cliente en marcha, ejecuta `docker compose stop r3-v1-b`. Tras los chequeos y la actualización DNS, v1 debe responder desde `r3-v1-a` y v2 debe seguir alternando entre sus dos nodos. Ejecuta `docker compose --profile alta up -d r3-v1-c` y comprueba que v1 también responde desde el nuevo nodo. Puedes consultar las direcciones de `check` para ver las réplicas sanas de cada grupo. Para cerrar el despliegue usa `docker compose --profile alta down`.

### Repetición 3

Esta rama identifica sus réplicas con el prefijo `r3-`. Con el cliente en marcha, sigue los pasos de baja y alta anteriores y observa la cabecera `X-Node` en ambas rutas.

### Comprobaciones realizadas

Maven empaquetó los dos módulos. Se comprobó el controlador con un contexto HTTP simulado para 0, 7 y 47 términos y para cuatro entradas inválidas (48, -1, texto y parámetro ausente), incluida la cabecera `X-Node`. Compose validó la configuración con el perfil de alta. La ejecución de las tres rondas con contenedores queda pendiente.

## Vídeo

Pendiente de añadir el enlace a la explicación individual (máximo 7 minutos).
