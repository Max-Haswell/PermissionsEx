package ru.tehkode.permissions.commands;

import org.bukkit.command.CommandSender;
import org.junit.Test;
import ru.tehkode.permissions.bukkit.PermissionsEx;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CommandsManagerTest {
	@Test
	public void requiredArgumentSyntaxOutranksOptionalFallback() {
		final Selection selected = new Selection();
		CommandsManager manager = new CommandsManager(null);
		manager.register(new RequiredHandler(selected));
		manager.register(new OptionalHandler(selected));
		CommandSender console = (CommandSender) Proxy.newProxyInstance(
				CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class}, new InvocationHandler() {
					@Override public Object invoke(Object proxy, Method method, Object[] args) {
						if ("getName".equals(method.getName())) return "Console";
						return null;
					}
				});

		assertTrue(manager.execute(console, new TestCommand(), new String[] {"probe", "value"}));
		assertEquals("required", selected.value);
	}

	@Test
	public void literalSyntaxOutranksLongerOptionalArgumentRegex() {
		final Selection selected = new Selection();
		CommandsManager manager = new CommandsManager(null);
		manager.register(new LiteralHandler(selected));
		manager.register(new OptionalHandler(selected));
		CommandSender console = (CommandSender) Proxy.newProxyInstance(
				CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class}, new InvocationHandler() {
					@Override public Object invoke(Object proxy, Method method, Object[] args) {
						if ("getName".equals(method.getName())) return "Console";
						return null;
					}
				});

		assertTrue(manager.execute(console, new TestCommand(), new String[] {"probe", "value"}));
		assertEquals("literal", selected.value);
	}

	@Test
	public void selectsTheMostSpecificMatchingSyntax() {
		final Selection selected = new Selection();
		CommandsManager manager = new CommandsManager(null);
		manager.register(new SpecificHandler(selected));
		manager.register(new GeneralHandler(selected));

		CommandSender console = (CommandSender) Proxy.newProxyInstance(
				CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class}, new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						if ("getName".equals(method.getName())) return "Console";
						return null;
					}
				});
		org.bukkit.command.Command command = new TestCommand();

		assertTrue(manager.execute(console, command, new String[] {
				"probe", "extremely-specific-literal-token", "value"}));
		assertEquals("specific", selected.value);
	}

	private static final class Selection {
		private String value;
	}

	public static class LiteralHandler implements CommandListener {
		private final Selection selected;
		LiteralHandler(Selection selected) { this.selected = selected; }
		@Override public void onRegistered(CommandsManager manager) { }

		@Command(name = "pex", syntax = "probe value", description = "literal")
		public void literal(PermissionsEx plugin, CommandSender sender, Map<String, String> args) {
			selected.value = "literal";
		}
	}

	public static class RequiredHandler implements CommandListener {
		private final Selection selected;
		RequiredHandler(Selection selected) { this.selected = selected; }
		@Override public void onRegistered(CommandsManager manager) { }

		@Command(name = "pex", syntax = "probe <value>", description = "required")
		public void required(PermissionsEx plugin, CommandSender sender, Map<String, String> args) {
			selected.value = "required";
		}
	}

	public static class OptionalHandler implements CommandListener {
		private final Selection selected;
		OptionalHandler(Selection selected) { this.selected = selected; }
		@Override public void onRegistered(CommandsManager manager) { }

		@Command(name = "pex", syntax = "probe [<optional>]", description = "optional")
		public void optional(PermissionsEx plugin, CommandSender sender, Map<String, String> args) {
			selected.value = "optional";
		}
	}

	public static class SpecificHandler implements CommandListener {
		private final Selection selected;
		SpecificHandler(Selection selected) { this.selected = selected; }
		@Override public void onRegistered(CommandsManager manager) { }

		@Command(name = "pex", syntax = "probe extremely-specific-literal-token <value>", description = "specific")
		public void specific(PermissionsEx plugin, CommandSender sender, Map<String, String> args) {
			selected.value = "specific";
		}
	}

	public static class GeneralHandler implements CommandListener {
		private final Selection selected;
		GeneralHandler(Selection selected) { this.selected = selected; }
		@Override public void onRegistered(CommandsManager manager) { }

		@Command(name = "pex", syntax = "probe <first> <second>", description = "general")
		public void general(PermissionsEx plugin, CommandSender sender, Map<String, String> args) {
			selected.value = "general";
		}
	}

	private static class TestCommand extends org.bukkit.command.Command {
		TestCommand() { super("pex"); }
		@Override public boolean execute(CommandSender sender, String commandLabel, String[] args) { return false; }
	}
}
