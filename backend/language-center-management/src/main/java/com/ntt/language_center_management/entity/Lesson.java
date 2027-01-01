/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.ntt.language_center_management.entity;

import com.ntt.language_center_management.enums.LessonStatus;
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
@Table(name = "lesson")
@NoArgsConstructor
@Getter
@Setter
public class Lesson implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer id;
    @Size(max = 255)
    @Column(name = "topic")
    private String topic;
    @Basic(optional = false)
    @NotNull
    @Column(name = "lesson_date")
    @Temporal(TemporalType.DATE)
    private Date lessonDate;
    @Column(name = "original_lesson_date")
    @Temporal(TemporalType.DATE)
    private Date originalLessonDate;
    @Size(max = 500)
    @Column(name = "reschedule_reason")
    private String rescheduleReason;
    @Column(name = "rescheduled_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date rescheduledAt;
    @Basic(optional = false)
    @NotNull
    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private LessonStatus status;
    @JoinColumn(name = "class_schedule_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private Classschedule classScheduleId;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "lessonId")
    private List<Attendance> attendanceList;

    public Lesson(Integer id) {
        this.id = id;
    }

    public Lesson(Integer id, Date lessonDate, LessonStatus status) {
        this.id = id;
        this.lessonDate = lessonDate;
        setStatus(status);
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
        if (!(object instanceof Lesson)) {
            return false;
        }
        Lesson other = (Lesson) object;
        if ((this.id == null && other.id != null) || (this.id != null && !this.id.equals(other.id))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "com.ntt.language_center_management.entity.Lesson[ id=" + id + " ]";
    }
    
}
