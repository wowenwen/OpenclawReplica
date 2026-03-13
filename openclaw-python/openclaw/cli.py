"""
OpenClaw CLI.

Command-line interface for OpenClaw.
"""

import asyncio
import logging
from typing import Optional

import typer
from rich.console import Console
from rich.logging import RichHandler

from openclaw.config import OpenClawConfig
from openclaw.gateway import GatewayServer
from openclaw.agent import AgentRunner
from openclaw.skill import SkillRegistry
from openclaw.channel import ChannelManager, WeChatBotAdapter
from openclaw.provider import AIProviderManager
from openclaw.security import SecurityManager
from openclaw.storage import StorageService

app = typer.Typer(
    name="openclaw",
    help="🦞 OpenClaw - A self-hosted AI assistant gateway"
)
console = Console()


def setup_logging(debug: bool = False):
    """Setup logging configuration."""
    level = logging.DEBUG if debug else logging.INFO
    
    logging.basicConfig(
        level=level,
        format="%(message)s",
        handlers=[
            RichHandler(
                console=console,
                show_path=debug,
                rich_tracebacks=True,
            )
        ]
    )


@app.command()
def run(
    host: str = typer.Option("0.0.0.0", "--host", "-h", help="Host to bind to"),
    port: int = typer.Option(8080, "--port", "-p", help="Port to listen on"),
    config_file: Optional[str] = typer.Option(None, "--config", "-c", help="Configuration file path"),
    token: Optional[str] = typer.Option(None, "--token", "-t", help="Gateway authentication token"),
    debug: bool = typer.Option(False, "--debug", "-d", help="Enable debug mode"),
):
    """Run the OpenClaw gateway server."""
    setup_logging(debug)
    
    console.print("""
╔════════════════════════════════════════════════════════════╗
║           OpenClaw Python - AI Assistant Gateway           ║
║                    Version 1.0.0                           ║
╚════════════════════════════════════════════════════════════╝
    """)
    
    # Load configuration
    if config_file:
        config = OpenClawConfig.from_file(config_file)
    else:
        config = OpenClawConfig()
    
    # Override with command-line options
    config.host = host
    config.port = port
    config.debug = debug
    if token:
        config.gateway_token = token
    
    # Initialize components
    asyncio.run(_run_gateway(config))


async def _run_gateway(config: OpenClawConfig):
    """Run the gateway server."""
    logger = logging.getLogger(__name__)
    
    # Initialize components
    logger.info("Initializing OpenClaw components...")
    
    security_manager = SecurityManager(config)
    storage = StorageService(config)
    await storage.initialize()
    
    skill_registry = SkillRegistry()
    await skill_registry.load_default_skills()
    
    provider_manager = AIProviderManager(config)
    
    channel_manager = ChannelManager()
    channel_manager.register_adapter(WeChatBotAdapter(config))
    
    agent_runner = AgentRunner(config, skill_registry, provider_manager)
    await agent_runner.start()
    
    # Create and start gateway
    gateway = GatewayServer(
        config=config,
        agent_runner=agent_runner,
        skill_registry=skill_registry,
        channel_manager=channel_manager,
        provider_manager=provider_manager,
        security_manager=security_manager,
        storage=storage,
    )
    
    logger.info(f"Starting OpenClaw Gateway on {config.host}:{config.port}")
    logger.info("Press Ctrl+C to stop")
    
    try:
        await gateway.start()
    except KeyboardInterrupt:
        logger.info("Shutting down...")
        await agent_runner.stop()
        await storage.close()


@app.command()
def version():
    """Show OpenClaw version."""
    console.print("OpenClaw Python v1.0.0")


@app.command()
def config():
    """Show current configuration."""
    setup_logging()
    
    cfg = OpenClawConfig()
    
    console.print("\n[bold]OpenClaw Configuration[/bold]\n")
    console.print(f"  Host: {cfg.host}")
    console.print(f"  Port: {cfg.port}")
    console.print(f"  Debug: {cfg.debug}")
    console.print(f"  Default Provider: {cfg.default_provider}")
    console.print(f"  Storage Path: {cfg.storage_path}")
    console.print(f"  Skills Path: {cfg.skills_path}")
    
    console.print("\n[bold]Providers:[/bold]")
    for name, provider in cfg.providers.items():
        console.print(f"  - {name}: {provider.model}")
    
    console.print("\n[bold]Channels:[/bold]")
    for name, channel in cfg.channels.items():
        console.print(f"  - {name}: {channel.type} ({'enabled' if channel.enabled else 'disabled'})")


def main():
    """Main entry point."""
    app()


if __name__ == "__main__":
    main()
