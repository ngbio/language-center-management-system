/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.ntt.language_center_management.entity;

import com.ntt.language_center_management.enums.CatalogStatus;
import com.ntt.language_center_management.enums.PublicationStatus;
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
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 *
 * @author THUAN
 */
@Entity
@Table(name = "course")
@NoArgsConstructor
@Getter
@Setter
public class Course implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer id;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 30)
    @Column(name = "course_code")
    private String courseCode;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 200)
    @Column(name = "course_name")
    private String courseName;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 220)
    @Column(name = "slug")
    private String slug;
    @Size(max = 500)
    @Column(name = "short_description")
    private String shortDescription;
    @Size(max = 1000)
    @Column(name = "description")
    private String description;
    @Size(max = 500)
    @Column(name = "thumbnail_url")
    private String thumbnailUrl;
    @Size(max = 500)
    @Column(name = "banner_url")
    private String bannerUrl;
    @Lob
    @Size(max = 65535)
    @Column(name = "target_audience")
    private String targetAudience;
    @Lob
    @Size(max = 65535)
    @Column(name = "prerequisites")
    private String prerequisites;
    @Lob
    @Size(max = 65535)
    @Column(name = "learning_outcomes")
    private String learningOutcomes;
    @Lob
    @Size(max = 65535)
    @Column(name = "syllabus_summary")
    private String syllabusSummary;
    @Size(max = 500)
    @Column(name = "certificate_info")
    private String certificateInfo;
    // @Max(value=?)  @Min(value=?)//if you know range of your decimal fields consider using these annotations to enforce field validation
    @Basic(optional = false)
    @NotNull
    @Column(name = "tuition_fee")
    private BigDecimal tuitionFee;
    @Basic(optional = false)
    @NotNull
    @Column(name = "total_sessions")
    private int totalSessions;
    @Column(name = "duration_hours")
    private Integer durationHours;
    @Basic(optional = false)
    @NotNull
    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private CatalogStatus status;
    @Basic(optional = false)
    @NotNull
    @Column(name = "publication_status")
    @Enumerated(EnumType.STRING)
    private PublicationStatus publicationStatus =
        PublicationStatus.DRAFT;
    @Column(name = "published_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date publishedAt;
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Basic(optional = false)
    @NotNull
    @Column(name = "is_featured")
    private boolean isFeatured;
    @Basic(optional = false)
    @NotNull
    @Column(name = "created_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date createdAt;
    @Column(name = "updated_at")
    @Temporal(TemporalType.TIMESTAMP)
    private Date updatedAt;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "courseId")
    @OrderBy("displayOrder ASC")
    private List<CourseSection> courseSectionList;
    @JoinColumn(name = "level_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private Level levelId;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "courseId")
    private List<Courseclass> courseclassList;

    public Course(Integer id) {
        this.id = id;
    }

    public Course(Integer id, String courseCode, String courseName, String slug, BigDecimal tuitionFee,
            int totalSessions, CatalogStatus status, PublicationStatus publicationStatus,
            boolean isFeatured, Date createdAt) {
        this.id = id;
        this.courseCode = courseCode;
        this.courseName = courseName;
        this.slug = slug;
        this.tuitionFee = tuitionFee;
        this.totalSessions = totalSessions;
        setStatus(status);
        setPublicationStatus(publicationStatus);
        this.isFeatured = isFeatured;
        this.createdAt = createdAt;
    }

    public boolean getIsFeatured() {
        return isFeatured;
    }

    public void setIsFeatured(boolean isFeatured) {
        this.isFeatured = isFeatured;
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
        if (!(object instanceof Course)) {
            return false;
        }
        Course other = (Course) object;
        if ((this.id == null && other.id != null) || (this.id != null && !this.id.equals(other.id))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "com.ntt.language_center_management.entity.Course[ id=" + id + " ]";
    }
    
}
