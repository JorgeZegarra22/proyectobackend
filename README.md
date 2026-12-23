# PetPatas · Backend

API para gestionar el catálogo, los servicios, el stock y los pedidos de PetPatas.

**Java 21 · Spring Boot · Maven · Spring Security · MariaDB**

## Arquitectura

```mermaid
flowchart LR
    A[React] -->|REST · JWT| B[Spring Boot]
    B -->|Spring Data JPA| C[(MariaDB)]
    B -->|Checkout| D[Stripe]
    D -->|Webhook| B
    B -->|WebSocket| A
```

[Ver el frontend y las capturas](https://github.com/JorgeZegarra22/proyectofront/tree/beta-petpatas)

![Catálogo de PetPatas](https://raw.githubusercontent.com/JorgeZegarra22/proyectofront/beta-petpatas/docs/capturas/catalogo.jpg)
