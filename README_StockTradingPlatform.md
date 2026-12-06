# Stock Trading Platform

A console-based Java simulation of a basic stock trading environment.
Built as **Task 2** of the CodeAlpha Java Programming Internship.

## Features
- Market data display with simulated price changes
- Buy and sell operations with balance and holding validation
- Portfolio view with average cost, current value and profit/loss per stock
- Performance tracking over time (one entry per simulated trading day)
- Transaction history
- File I/O: portfolio, prices and history are saved to `portfolio.txt` and reloaded on the next run

## OOP Design
| Class | Responsibility |
|---|---|
| `Stock` | Symbol, name, current and previous price |
| `Market` | Holds all stocks and simulates daily price moves |
| `Transaction` | One buy or sell record |
| `Portfolio` | Cash, holdings, cost basis, history and trading logic |

## How to Run
```bash
javac StockTradingPlatform.java
java StockTradingPlatform
```

You start with Rs. 100,000 of virtual cash. Prices are simulated and are not real market data.

## Author
R. Divyadharshini
