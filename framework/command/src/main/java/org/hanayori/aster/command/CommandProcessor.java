package org.hanayori.aster.command;

import org.hanayori.aster.command.annotation.Command;
import org.hanayori.aster.command.annotation.Subcommand;
import org.hanayori.aster.component.ComponentContainer;
import org.hanayori.aster.component.ComponentProcessor;
import org.hanayori.aster.component.Service;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

@Service
public class CommandProcessor implements ComponentProcessor {

    @Override
    public void process(ComponentContainer container, Object component) {
        if (component instanceof ParameterType<?> parameterType) {
            container.get(CommandService.class).registerType(typeOf(parameterType), parameterType);
        }
        if (isCommand(component.getClass())) {
            container.get(CommandService.class).register(component);
        }
    }

    @SuppressWarnings("unchecked")
    private static Class<Object> typeOf(ParameterType<?> parameterType) {
        for (Type type : parameterType.getClass().getGenericInterfaces()) {
            if (type instanceof ParameterizedType parameterized && parameterized.getRawType() == ParameterType.class
                && parameterized.getActualTypeArguments()[0] instanceof Class<?> argument) {
                return (Class<Object>) argument;
            }
        }
        throw new IllegalStateException(parameterType.getClass().getName()
            + " must implement ParameterType<YourType> directly, or register it with CommandService.registerType");
    }

    private static boolean isCommand(Class<?> type) {
        if (type.isAnnotationPresent(Command.class)) {
            return true;
        }
        for (Method method : type.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Command.class) || method.isAnnotationPresent(Subcommand.class)) {
                return true;
            }
        }
        return false;
    }
}
