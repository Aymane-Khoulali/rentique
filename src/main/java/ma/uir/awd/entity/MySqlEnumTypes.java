package ma.uir.awd.entity;

import java.io.Serializable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

import org.hibernate.HibernateException;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.usertype.UserType;

public final class MySqlEnumTypes {

    private MySqlEnumTypes() {
    }

    public abstract static class Base<E extends Enum<E>>
            implements UserType {

        private final Class<E> enumClass;

        protected Base(Class<E> enumClass) {
            this.enumClass = enumClass;
        }

        @Override
        public int[] sqlTypes() {
            return new int[]{Types.CHAR};
        }

        @Override
        public Class<E> returnedClass() {
            return enumClass;
        }

        @Override
        public boolean equals(Object x, Object y) {
            return x == y;
        }

        @Override
        public int hashCode(Object x) {
            return x == null ? 0 : x.hashCode();
        }

        @Override
        public Object nullSafeGet(
                ResultSet rs,
                String[] names,
                SharedSessionContractImplementor session,
                Object owner
        ) throws SQLException {
            String value = rs.getString(names[0]);

            if (value == null) {
                return null;
            }

            try {
                return Enum.valueOf(enumClass, value);
            } catch (IllegalArgumentException exception) {
                throw new HibernateException(
                        "Unexpected " + enumClass.getSimpleName()
                                + " database value: " + value,
                        exception
                );
            }
        }

        @Override
        public void nullSafeSet(
                PreparedStatement statement,
                Object value,
                int index,
                SharedSessionContractImplementor session
        ) throws SQLException {
            if (value == null) {
                statement.setNull(index, Types.CHAR);
            } else {
                statement.setString(index, ((Enum<?>) value).name());
            }
        }

        @Override
        public Object deepCopy(Object value) {
            return value;
        }

        @Override
        public boolean isMutable() {
            return false;
        }

        @Override
        public Serializable disassemble(Object value) {
            return (Serializable) value;
        }

        @Override
        public Object assemble(Serializable cached, Object owner) {
            return cached;
        }

        @Override
        public Object replace(Object original, Object target, Object owner) {
            return original;
        }
    }

    public static final class FuelTypeMapping
            extends Base<Vehicle.FuelType> {

        public FuelTypeMapping() {
            super(Vehicle.FuelType.class);
        }
    }

    public static final class GearboxMapping
            extends Base<Vehicle.Gearbox> {

        public GearboxMapping() {
            super(Vehicle.Gearbox.class);
        }
    }

    public static final class StatusMapping
            extends Base<Vehicle.Status> {

        public StatusMapping() {
            super(Vehicle.Status.class);
        }
    }
}
