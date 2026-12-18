package org.hanayori.aster.gradle;

import org.gradle.api.Action;
import org.gradle.api.Task;
import org.gradle.api.tasks.compile.JavaCompile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.AdviceAdapter;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

final class InjectWeaver implements Action<Task> {

    private static final String ASTER = "org/hanayori/aster/Aster";
    private static final String INJECT_DESC = "(Ljava/lang/Object;)Ljava/lang/Object;";
    private static final String INJECT = "Lorg/hanayori/aster/component/Inject;";
    // classes with these are created, and so injected, by their container
    private static final List<String> COMPONENTS = Stream.of("Service", "Bean", "Singleton", "Factory", "Configuration")
        .map(name -> "Lorg/hanayori/aster/component/" + name + ";").toList();
    private static final String PLUGIN = "org/hanayori/aster/plugin/Plugin";

    @Override
    public void execute(Task task) {
        Path dir = ((JavaCompile) task).getDestinationDirectory().get().getAsFile().toPath();
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".class"))::iterator) {
                byte[] woven = weave(Files.readAllBytes(file));
                if (woven != null) {
                    Files.write(file, woven);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @return the class with {@code Aster.inject(this)} right after each constructor's super/this call, or
     * {@code null} if it has no {@code @Inject} fields, Aster creates it itself, or it is already woven
     */
    static byte[] weave(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.EXPAND_FRAMES);

        // components and the main class are created and injected by their container;
        // static @Inject fields are injected by the container on start, not on construction
        if ((node.access & Opcodes.ACC_INTERFACE) != 0 || PLUGIN.equals(node.superName)
            || COMPONENTS.stream().anyMatch(component -> has(node.visibleAnnotations, component))
            || node.fields.stream().noneMatch(field -> (field.access & Opcodes.ACC_STATIC) == 0 && has(field.visibleAnnotations, INJECT))
            || callsInject(node)) {
            return null;
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("<init>")) {
                    return visitor;
                }
                return new AdviceAdapter(Opcodes.ASM9, visitor, access, name, descriptor) {
                    private String constructorOwner;

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        // onMethodEnter runs inside this call when it is the super/this(...) call
                        if (opcode == INVOKESPECIAL && name.equals("<init>")) {
                            this.constructorOwner = owner;
                        }
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    }

                    @Override
                    protected void onMethodEnter() {
                        // this(...) runs a constructor of this class, which injects already
                        if (node.name.equals(this.constructorOwner)) {
                            return;
                        }
                        loadThis();
                        visitMethodInsn(INVOKESTATIC, ASTER, "inject", INJECT_DESC, false);
                        pop();
                    }
                };
            }
        });
        return writer.toByteArray();
    }

    private static boolean has(List<AnnotationNode> annotations, String descriptor) {
        return annotations != null && annotations.stream().anyMatch(annotation -> annotation.desc.equals(descriptor));
    }

    private static boolean callsInject(ClassNode node) {
        for (MethodNode method : node.methods) {
            if (!method.name.equals("<init>")) {
                continue;
            }
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.owner.equals(ASTER) && call.name.equals("inject")) {
                    return true;
                }
            }
        }
        return false;
    }
}
