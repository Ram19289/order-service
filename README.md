# order-service

## Purpose

The entry point for shoppers. It owns the item catalog, the shopping cart and the orders, and starts the order flow by publishing events to Kafka.

## Responsibilities

- Search the item catalog by name.
- Add, view and remove items in a user's cart.
- Check out: turn the cart into an order with status `CREATED`.
- Update the order status to `PAID` or `FAILED` when it receives the payment result.

## Does not do

- Take payments (payment-service).
- Send notifications (notification-service).
- Generate invoices (invoice-service).

## API (planned)

| Method | Path | Description |
|---|---|---|
| GET | `/api/items?search=&page=` | Search items |
| POST | `/api/cart/items` | Add an item to the cart |
| GET | `/api/cart/{userId}` | View the cart |
| DELETE | `/api/cart/items/{id}` | Remove a cart item |
| POST | `/api/orders/checkout` | Create an order from the cart |

## Kafka

| Direction | Topic |
|---|---|
| Publishes | `item-added`, `cart-updated`, `order-created` |
| Consumes | `payment-completed`, `payment-failed` |

## Data

Its own database: `Item`, `Cart`, `CartItem`, `Order`.

## Run

- Port: `8081`
- Depends on: Kafka (`localhost:9092`)
