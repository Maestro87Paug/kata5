# Kata 5 · Balanceo de Fibonacci con NGINX y Consul

El cliente consulta dos versiones de Fibonacci a través de NGINX. Ambas calculan la misma serie. Cada petición devuelve un array JSON y la cabecera `X-Node` identifica la réplica que la atendió. Se admiten entre 0 y 47 términos, desde la lista vacía hasta el último término representable con un `int`. Un valor fuera de rango, ausente o no entero devuelve HTTP 400.

| Ruta pública (GET) | Upstream NGINX | Servicio en Consul | Réplicas iniciales |
| --- | --- | --- | --- |
| `/api/v1/fibonacci/?n=7` | `fibonacci_v1` | `fibonacci-v1` | `v1-a`, `v1-b` |
| `/api/v2/fibonacci/?n=7` | `fibonacci_v2` | `fibonacci-v2` | `v2-a`, `v2-b` |

## Compilar y ejecutar

Desde la raíz de `kata5`, con JDK 25, Maven 3.9 y Docker con Compose v2 y contenedores Linux:

```sh
mvn -f fibonacci-service/pom.xml package
mvn -f fibonacci-client/pom.xml package
cd load-balancer
docker compose up -d --wait
java -jar ../fibonacci-client/target/fibonacci-client-1.0.jar
```

El cliente imprime versión, nodo y resultado hasta pulsar Ctrl+C. Si recibe un número de rondas (`java -jar ../fibonacci-client/target/fibonacci-client-1.0.jar 20`), se detiene al terminarlas e imprime un resumen con las réplicas que respondieron en cada ruta y cuántas veces v1 y v2 devolvieron un cuerpo distinto. La primera resolución puede tardar unos segundos. Desde otra terminal se puede consultar una ruta con `curl -i "http://localhost:8080/api/v1/fibonacci/?n=7"`. El cuerpo esperado es `[0,1,1,2,3,5,8]`.

## Componentes

- `fibonacci-service` contiene el arranque (`Main`), el cálculo de la serie (`Fibonacci`), los endpoints HTTP (`Webservice`, Javalin 7.2.4) y el alta y la baja de cada instancia en Consul (`ConsulRegistry`). Al recibir la señal de parada, la réplica se da de baja en Consul antes de cerrarse. Gson 2.14.0 serializa la respuesta y los datos de registro. Los tests (`FibonacciTest`, JUnit 5.12.2) se ejecutan con `mvn package`.
- `fibonacci-client` contiene el cliente Java que envía el mismo valor de `n` a las dos rutas en cada vuelta.
- `load-balancer` contiene el despliegue Compose, la configuración NGINX y las consultas de salud. En la red privada, cada JVM Temurin 25 escucha en su propia IP, puerto 8081. Al arrancar anuncia esa dirección a Consul 1.21.5 con un chequeo HTTP a `/health` cada 2 s.
- NGINX 1.28.0 publica el puerto 8080 del equipo y descubre destinos por DNS SRV en `consul:8600`. Cada upstream actualiza su zona compartida con una caché DNS de 2 s. La interfaz y la API de Consul están disponibles en http://localhost:8500.

## Verificar el reparto, la baja y el alta

Desde `load-balancer`, con el cliente en marcha, ejecuta `docker compose stop v1-b`. Tras los chequeos y la actualización DNS, v1 debe responder desde `v1-a` y v2 debe seguir alternando entre sus dos nodos. Ejecuta `docker compose --profile alta up -d v1-c` y comprueba que v1 también responde desde el nuevo nodo. Puedes consultar las direcciones de `check` para ver las réplicas sanas de cada grupo. Para cerrar el despliegue usa `docker compose --profile alta down`.

### Comprobaciones realizadas

`FibonacciTest` cubre 0, 1, 7 y 47 términos y rechaza -1 y 48. Con el despliegue en marcha (Docker 29.9.1), el cliente en modo resumen con 20 rondas dio:

| Paso | v1 | v2 | Cuerpos distintos |
| --- | --- | --- | --- |
| Reparto inicial | `v1-a=10, v1-b=10` | `v2-a=10, v2-b=10` | 0 |
| `docker compose stop v1-b` | `v1-a=20` | `v2-a=10, v2-b=10` | 0 |
| `docker compose --profile alta up -d v1-c` | `v1-a=10, v1-c=10` | `v2-a=10, v2-b=10` | 0 |

NGINX no se recargó en ningún paso. Tras la baja, `check` solo listaba `v1-a` como sana; tras el alta, `v1-a` y `v1-c`. Además, `n=48`, `n=abc` y la ausencia de `n` devuelven 400, y cualquier otra ruta devuelve 404.

Durante la verificación apareció un caso borde: sin baja explícita, `v1-c` reutilizó la IP de `v1-b`, y el chequeo antiguo de `v1-b` volvió a pasar en Consul. Por eso cada réplica se da de baja al pararse.

## Repeticiones

La kata se repitió tres veces en las ramas `repeticion-1`, `repeticion-2` y `repeticion-3`, con los mismos upstreams. La variación pequeña es el prefijo de los identificadores de réplica (`r1-`, `r2-`, `r3-`) y el nombre del proyecto Compose. En cada repetición se siguen los mismos pasos de reparto, baja y alta, cambiando los nombres de las réplicas.

## Vídeo

Pendiente de añadir el enlace a la explicación individual (máximo 7 minutos).
