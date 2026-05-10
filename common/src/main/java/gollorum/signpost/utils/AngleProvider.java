package gollorum.signpost.utils;

import gollorum.signpost.utils.math.Angle;
import gollorum.signpost.utils.serialization.BufferSerializable;
import gollorum.signpost.utils.serialization.CompoundSerializable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;

public interface AngleProvider {

    Angle get();

    public static final class Literal implements AngleProvider {
        private final Angle angle;

        public Literal(Angle angle) { this.angle = angle; }

        @Override
        public Angle get() { return angle; }
    }

    public static AngleProvider fetchFrom(CompoundTag tag, HolderLookup.Provider provider) {
        return CompoundSerializer.isContainedIn(tag)
            ? CompoundSerializer.decode(tag, provider)
            : new Literal(Angle.CompoundSerializer.decode(tag, provider));
    }
    public static final CompoundSerializable<AngleProvider> CompoundSerializer = new CompoundSerializable<>() {
        @Override
        public void encode(CompoundTag compound, AngleProvider angleProvider, HolderLookup.Provider provider) {
            compound.putString("type", "literal");
            compound.put("angle", Angle.CompoundSerializer.encode(angleProvider.get(), provider));
        }

        @Override
        public boolean isContainedIn(CompoundTag compound) {
            return compound.contains("type") || Angle.CompoundSerializer.isContainedIn(compound);
        }

        @Override
        public AngleProvider decode(CompoundTag compound, HolderLookup.Provider provider) {
            String type = compound.getString("type");
            // Older worlds may store a "waystone" angle-provider type; we no longer track waystones,
            // so fall back to the cached angle as a literal value (keeps signs pointing where they last were).
            if (type.equals("literal")) return new Literal(Angle.CompoundSerializer.decode(compound.getCompound("angle"), provider));
            else if (type.equals("waystone")) return new Literal(Angle.CompoundSerializer.decode(compound.getCompound("cachedAngle"), provider));
            else if(Angle.CompoundSerializer.isContainedIn(compound)) return new Literal(Angle.CompoundSerializer.decode(compound, provider));
            else throw new RuntimeException("Invalid angle provider type " + type);
        }
    };

    public static final BufferSerializable<AngleProvider> BufferSerializer = new BufferSerializable<>() {

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, AngleProvider angleProvider) {
            buffer.writeUtf("literal");
            Angle.BufferSerializer.encode(buffer, angleProvider.get());
        }

        @Override
        public AngleProvider decode(RegistryFriendlyByteBuf buffer) {
            return switch (buffer.readUtf()) {
                case "literal", "waystone" -> new Literal(Angle.BufferSerializer.decode(buffer));
                default -> throw new RuntimeException("Invalid angle provider type");
            };
        }

        @Override
        public Class<AngleProvider> getTargetClass() {
            return AngleProvider.class;
        }

    };
}
