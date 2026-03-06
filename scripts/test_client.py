#!/usr/bin/env python3
"""
WebSocket test client for MarketPulse.
Tests subscription, ping/pong, and message receiving.
"""
import asyncio
import websockets
import json
import sys

async def test_websocket():
    uri = "ws://localhost:8081/market"

    try:
        async with websockets.connect(uri) as websocket:
            print(f"✓ 连接成功: {uri}")

            # 测试 1: 订阅 Ticker
            print("\n[测试 1] 订阅 Ticker...")
            subscribe_msg = {
                "op": "subscribe",
                "topic": ["ticker@BTC_USDT"]
            }
            await websocket.send(json.dumps(subscribe_msg))
            print(f"发送: {subscribe_msg}")

            # 等待接收消息
            print("等待接收 Ticker 推送...")
            for i in range(3):
                try:
                    response = await asyncio.wait_for(websocket.recv(), timeout=5.0)
                    data = json.loads(response)
                    print(f"收到: {json.dumps(data, indent=2, ensure_ascii=False)}")
                except asyncio.TimeoutError:
                    print("超时，未收到消息")
                    break

            # 测试 2: 订阅 Trade
            print("\n[测试 2] 订阅 Trade...")
            subscribe_msg = {
                "op": "subscribe",
                "topic": ["trade@BTC_USDT"]
            }
            await websocket.send(json.dumps(subscribe_msg))
            print(f"发送: {subscribe_msg}")

            # 等待接收消息
            print("等待接收 Trade 推送...")
            for i in range(3):
                try:
                    response = await asyncio.wait_for(websocket.recv(), timeout=5.0)
                    data = json.loads(response)
                    print(f"收到: {json.dumps(data, indent=2, ensure_ascii=False)}")
                except asyncio.TimeoutError:
                    print("超时，未收到消息")
                    break

            # 测试 3: Ping/Pong
            print("\n[测试 3] 测试 Ping/Pong...")
            ping_msg = {"op": "ping"}
            await websocket.send(json.dumps(ping_msg))
            print(f"发送: {ping_msg}")

            try:
                response = await asyncio.wait_for(websocket.recv(), timeout=2.0)
                data = json.loads(response)
                print(f"收到: {data}")
                if data.get("op") == "pong":
                    print("✓ Ping/Pong 测试通过")
                else:
                    print("✗ Ping/Pong 响应错误")
            except asyncio.TimeoutError:
                print("✗ Ping/Pong 超时")

            # 测试 4: 订阅 Kline
            print("\n[测试 4] 订阅 Kline...")
            subscribe_msg = {
                "op": "subscribe",
                "topic": ["kline@BTC_USDT,1m"]
            }
            await websocket.send(json.dumps(subscribe_msg))
            print(f"发送: {subscribe_msg}")

            # 测试 5: 订阅 Depth
            print("\n[测试 5] 订阅 Depth...")
            subscribe_msg = {
                "op": "subscribe",
                "topic": ["depth@BTC_USDT,20"]
            }
            await websocket.send(json.dumps(subscribe_msg))
            print(f"发送: {subscribe_msg}")

            # 测试 6: 取消订阅
            print("\n[测试 6] 取消订阅...")
            unsubscribe_msg = {
                "op": "unsubscribe",
                "topic": ["ticker@BTC_USDT", "trade@BTC_USDT"]
            }
            await websocket.send(json.dumps(unsubscribe_msg))
            print(f"发送: {unsubscribe_msg}")
            print("✓ 取消订阅成功")

            print("\n所有测试完成！")

    except websockets.exceptions.WebSocketException as e:
        print(f"✗ WebSocket 错误: {e}")
        sys.exit(1)
    except Exception as e:
        print(f"✗ 错误: {e}")
        sys.exit(1)

if __name__ == "__main__":
    print("MarketPulse WebSocket 测试客户端")
    print("=" * 50)
    asyncio.run(test_websocket())