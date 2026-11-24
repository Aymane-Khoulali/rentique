package ma.uir.awd.entity;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

import org.hibernate.annotations.Type;

@Entity
@Table(name = "equipment")
public class Equipment {

    public enum Kind {
        PHYSICAL,
        SERVICE
    }

    public static final class KindMapping
            extends MySqlEnumTypes.Base<Kind> {

        public KindMapping() {
            super(Kind.class);
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "name", nullable = false, length = 100, unique = true)
    private String name;

    @Column(name = "daily_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyPrice;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Type(type = "ma.uir.awd.entity.Equipment$KindMapping")
    @Column(name = "kind", nullable = false)
    private Kind kind = Kind.PHYSICAL;

    protected Equipment() {
    }

    public Equipment(String name, BigDecimal dailyPrice, Kind kind) {
        this.name = name;
        this.dailyPrice = dailyPrice;
        this.kind = kind;
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getDailyPrice() {
        return dailyPrice;
    }

    public void setDailyPrice(BigDecimal dailyPrice) {
        this.dailyPrice = dailyPrice;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Kind getKind() {
        return kind;
    }

    public void setKind(Kind kind) {
        this.kind = kind;
    }
}
