/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.ntt.language_center_management.entity;

import com.ntt.language_center_management.enums.EnrollmentPaymentStatus;
import com.ntt.language_center_management.enums.EnrollmentStatus;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import jakarta.persistence.Basic;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 *
 * @author THUAN
 */
@Entity
@Table(name = "enrollment")
@NoArgsConstructor
@Getter
@Setter
public class Enrollment implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer id;
    @Basic(optional = false)
    @NotNull
    @Column(name = "enrollment_date")
    @Temporal(TemporalType.TIMESTAMP)
    private Date enrollmentDate;
    // @Max(value=?)  @Min(value=?)//if you know range of your decimal fields consider using these annotations to enforce field validation
    @Basic(optional = false)
    @NotNull
    @Column(name = "amount_due")
    private BigDecimal amountDue;
    @Basic(optional = false)
    @NotNull
    @Column(name = "enrollment_status")
    @Enumerated(EnumType.STRING)
    private EnrollmentStatus enrollmentStatus;
    @Basic(optional = false)
    @NotNull
    @Column(name = "payment_status")
    @Enumerated(EnumType.STRING)
    private EnrollmentPaymentStatus paymentStatus;
    @Column(name = "confirmed_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date confirmedAt;
    @Basic(optional = false)
    @NotNull
    @Column(name = "payment_deadline")
    @Temporal(TemporalType.TIMESTAMP)
    private Date paymentDeadline;
    @Column(name = "cancelled_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date cancelledAt;
    @Size(max = 500)
    @Column(name = "cancellation_reason")
    private String cancellationReason;
    @JoinColumn(name = "course_class_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private Courseclass courseClassId;
    @JoinColumn(name = "student_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private Student studentId;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "enrollmentId")
    private List<Payment> paymentList;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "enrollmentId")
    private List<Attendance> attendanceList;

    public Enrollment(Integer id) {
        this.id = id;
    }

    public Enrollment(Integer id, Date enrollmentDate, BigDecimal amountDue,
            EnrollmentStatus enrollmentStatus, EnrollmentPaymentStatus paymentStatus) {
        this.id = id;
        this.enrollmentDate = enrollmentDate;
        this.amountDue = amountDue;
        setEnrollmentStatus(enrollmentStatus);
        setPaymentStatus(paymentStatus);
    }

    @Override
    public int hashCode() {
        int hash = 0;
        hash += (id != null ? id.hashCode() : 0);
        return hash;
    }

    @Override
    public boolean equals(Object object) {
        // TODO: Warning - this method won't work in the case the id fields are not set
        if (!(object instanceof Enrollment)) {
            return false;
        }
        Enrollment other = (Enrollment) object;
        if ((this.id == null && other.id != null) || (this.id != null && !this.id.equals(other.id))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "com.ntt.language_center_management.entity.Enrollment[ id=" + id + " ]";
    }
    
}
