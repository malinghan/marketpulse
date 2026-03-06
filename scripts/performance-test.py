#!/usr/bin/env python3
"""
MarketPulse 性能测试脚本
用于测试 WebSocket 连接的并发性能和消息吞吐量
"""

import asyncio
import websockets
import json
import time
import statistics
from datetime import datetime
from collections import defaultdict
import argparse
import sys

class PerformanceTest:
    def __init__(self, url, num_connections, duration):
        self.url = url
        self.num_connections = num_connections
        self.duration = duration

        # 统计数据
        self.connections_established = 0
        self.connections_failed = 0
        self.messages_received = defaultdict(int)
        self.total_messages = 0
        self.latencies = []
        self.start_time = None
        self.end_time = None

        # 连接列表
        self.connections = []

    async def connect_client(self, client_id):
        """单个客户端连接"""
        try:
            async with websockets.connect(self.url, timeout=10) as ws:
                self.connections_established += 1
                print(f"[{client_id}] 连接成功")

                # 订阅多个主题
                subscribe_msg = {
                    "id": f"{client_id}-sub",
                    "method": "subscribe",
                    "params": [
                        "trade@BTC_USDT",
                        "ticker@BTC_USDT",
                        "kline@BTC_USDT,1m"
                    ]
                }
                await ws.send(json.dumps(subscribe_msg))

                # 接收消息
                end_time = time.time() + self.duration
                while time.time() < end_time:
                    try:
                        message = await asyncio.wait_for(ws.recv(), timeout=1.0)

                        # 记录消息
                        self.total_messages += 1

                        # 解析消息类型
                        if message == 'pong':
                            self.messages_received['pong'] += 1
                        else:
                            try:
                                data = json.loads(message)
                                topic = data.get('topic', 'unknown')
                                self.messages_received[topic] += 1

                                # 计算延迟 (如果消息包含时间戳)
                                if 'data' in data and 't' in data['data']:
                                    msg_time = data['data']['t']
                                    latency = time.time() * 1000 - msg_time
                                    if latency > 0 and latency < 10000:  # 过滤异常值
                                        self.latencies.append(latency)
                            except json.JSONDecodeError:
                                self.messages_received['invalid'] += 1

                    except asyncio.TimeoutError:
                        # 发送心跳
                        await ws.send('ping')
                        continue
                    except Exception as e:
                        print(f"[{client_id}] 接收消息错误: {e}")
                        break

                print(f"[{client_id}] 测试完成，断开连接")

        except Exception as e:
            self.connections_failed += 1
            print(f"[{client_id}] 连接失败: {e}")

    async def run(self):
        """运行性能测试"""
        print("=" * 60)
        print("MarketPulse 性能测试")
        print("=" * 60)
        print(f"WebSocket URL: {self.url}")
        print(f"并发连接数: {self.num_connections}")
        print(f"测试时长: {self.duration} 秒")
        print("=" * 60)
        print()

        self.start_time = time.time()

        # 创建并发连接
        tasks = []
        for i in range(self.num_connections):
            task = asyncio.create_task(self.connect_client(i + 1))
            tasks.append(task)

            # 分批创建连接，避免瞬间压力过大
            if (i + 1) % 10 == 0:
                await asyncio.sleep(0.1)

        # 等待所有任务完成
        await asyncio.gather(*tasks, return_exceptions=True)

        self.end_time = time.time()

        # 打印测试结果
        self.print_results()

    def print_results(self):
        """打印测试结果"""
        print()
        print("=" * 60)
        print("测试结果")
        print("=" * 60)

        # 基本统计
        print("\n【连接统计】")
        print(f"  目标连接数: {self.num_connections}")
        print(f"  成功连接数: {self.connections_established}")
        print(f"  失败连接数: {self.connections_failed}")
        success_rate = (self.connections_established / self.num_connections * 100) if self.num_connections > 0 else 0
        print(f"  连接成功率: {success_rate:.2f}%")

        # 消息统计
        print("\n【消息统计】")
        print(f"  总消息数: {self.total_messages}")

        actual_duration = self.end_time - self.start_time
        throughput = self.total_messages / actual_duration if actual_duration > 0 else 0
        print(f"  测试时长: {actual_duration:.2f} 秒")
        print(f"  消息吞吐量: {throughput:.2f} msg/s")

        print("\n  按主题分类:")
        for topic, count in sorted(self.messages_received.items()):
            percentage = (count / self.total_messages * 100) if self.total_messages > 0 else 0
            print(f"    {topic}: {count} ({percentage:.2f}%)")

        # 延迟统计
        if self.latencies:
            print("\n【延迟统计】")
            print(f"  样本数: {len(self.latencies)}")
            print(f"  平均延迟: {statistics.mean(self.latencies):.2f} ms")
            print(f"  中位数延迟: {statistics.median(self.latencies):.2f} ms")
            print(f"  最小延迟: {min(self.latencies):.2f} ms")
            print(f"  最大延迟: {max(self.latencies):.2f} ms")

            # 计算百分位数
            sorted_latencies = sorted(self.latencies)
            p50 = sorted_latencies[int(len(sorted_latencies) * 0.50)]
            p90 = sorted_latencies[int(len(sorted_latencies) * 0.90)]
            p95 = sorted_latencies[int(len(sorted_latencies) * 0.95)]
            p99 = sorted_latencies[int(len(sorted_latencies) * 0.99)]

            print(f"  P50 延迟: {p50:.2f} ms")
            print(f"  P90 延迟: {p90:.2f} ms")
            print(f"  P95 延迟: {p95:.2f} ms")
            print(f"  P99 延迟: {p99:.2f} ms")
        else:
            print("\n【延迟统计】")
            print("  无延迟数据 (消息中可能不包含时间戳)")

        # 性能评估
        print("\n【性能评估】")

        # 连接性能
        if success_rate >= 99:
            print("  ✅ 连接性能: 优秀")
        elif success_rate >= 95:
            print("  ⚠️  连接性能: 良好")
        else:
            print("  ❌ 连接性能: 需要改进")

        # 吞吐量性能
        if throughput >= 10000:
            print("  ✅ 吞吐量性能: 优秀")
        elif throughput >= 5000:
            print("  ⚠️  吞吐量性能: 良好")
        else:
            print("  ❌ 吞吐量性能: 需要改进")

        # 延迟性能
        if self.latencies:
            if p99 < 100:
                print("  ✅ 延迟性能: 优秀")
            elif p99 < 200:
                print("  ⚠️  延迟性能: 良好")
            else:
                print("  ❌ 延迟性能: 需要改进")

        print("\n" + "=" * 60)

        # 生成 JSON 报告
        self.generate_json_report()

    def generate_json_report(self):
        """生成 JSON 格式的测试报告"""
        report = {
            "test_info": {
                "url": self.url,
                "num_connections": self.num_connections,
                "duration": self.duration,
                "start_time": datetime.fromtimestamp(self.start_time).isoformat(),
                "end_time": datetime.fromtimestamp(self.end_time).isoformat()
            },
            "connection_stats": {
                "target": self.num_connections,
                "established": self.connections_established,
                "failed": self.connections_failed,
                "success_rate": (self.connections_established / self.num_connections * 100) if self.num_connections > 0 else 0
            },
            "message_stats": {
                "total": self.total_messages,
                "throughput": self.total_messages / (self.end_time - self.start_time),
                "by_topic": dict(self.messages_received)
            },
            "latency_stats": {}
        }

        if self.latencies:
            sorted_latencies = sorted(self.latencies)
            report["latency_stats"] = {
                "count": len(self.latencies),
                "mean": statistics.mean(self.latencies),
                "median": statistics.median(self.latencies),
                "min": min(self.latencies),
                "max": max(self.latencies),
                "p50": sorted_latencies[int(len(sorted_latencies) * 0.50)],
                "p90": sorted_latencies[int(len(sorted_latencies) * 0.90)],
                "p95": sorted_latencies[int(len(sorted_latencies) * 0.95)],
                "p99": sorted_latencies[int(len(sorted_latencies) * 0.99)]
            }

        # 保存到文件
        filename = f"performance_test_{datetime.now().strftime('%Y%m%d_%H%M%S')}.json"
        with open(filename, 'w', encoding='utf-8') as f:
            json.dump(report, f, indent=2, ensure_ascii=False)

        print(f"\n测试报告已保存到: {filename}")


def main():
    parser = argparse.ArgumentParser(description='MarketPulse 性能测试工具')
    parser.add_argument('--url', default='ws://localhost:8080/market', help='WebSocket URL')
    parser.add_argument('--connections', type=int, default=10, help='并发连接数')
    parser.add_argument('--duration', type=int, default=60, help='测试时长(秒)')

    args = parser.parse_args()

    # 检查参数
    if args.connections <= 0:
        print("错误: 并发连接数必须大于 0")
        sys.exit(1)

    if args.duration <= 0:
        print("错误: 测试时长必须大于 0")
        sys.exit(1)

    # 运行测试
    test = PerformanceTest(args.url, args.connections, args.duration)

    try:
        asyncio.run(test.run())
    except KeyboardInterrupt:
        print("\n\n测试被用户中断")
        sys.exit(1)


if __name__ == '__main__':
    main()
