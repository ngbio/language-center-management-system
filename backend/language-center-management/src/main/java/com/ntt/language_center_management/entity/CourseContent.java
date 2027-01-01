/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.ntt.language_center_management.entity;

import com.ntt.language_center_management.enums.CourseContentType;
import com.ntt.language_center_management.enums.PublicationStatus;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 *
 * @author THUAN
 */
@Entity
@Table(name = "course_content")
@NoArgsConstructor
@Getter
@Setter
public class CourseContent implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Integer id;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 255)
    @Column(name = "title")
    private String title;
    @Lob
    @Size(max = 65535)
    @Column(name = "summary")
    private String summary;
    @Lob
    @Size(max = 2147483647)
    @Column(name = "content_html")
    private String contentHtml;
    @Size(max = 500)
    @Column(name = "audio_url")
    private String audioUrl;
    @Size(max = 500)
    @Column(name = "video_url")
    private String videoUrl;
    @Size(max = 500)
    @Column(name = "document_url")
    private String documentUrl;
    @Basic(optional = false)
    @NotNull
    @Column(name = "content_type")
    @Enumerated(EnumType.STRING)
    private CourseContentType contentType =
        CourseContentType.LESSON;
    @Basic(optional = false)
    @NotNull
    @Column(name = "display_order")
    private int displayOrder;
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Basic(optional = false)
    @NotNull
    @Column(name = "is_preview")
    private boolean isPreview;
    @Basic(optional = false)
    @NotNull
    @Column(name = "publication_status")
    @Enumerated(EnumType.STRING)
    private PublicationStatus publicationStatus =
        PublicationStatus.DRAFT;
    @JoinColumn(name = "section_id", referencedColumnName = "id")
    @ManyToOne(optional = false)
    private CourseSection sectionId;

    public CourseContent(Integer id) {
        this.id = id;
    }

    public CourseContent(Integer id, String title, CourseContentType contentType, int displayOrder,
            boolean isPreview, PublicationStatus publicationStatus) {
        this.id = id;
        this.title = title;
        setContentType(contentType);
        this.displayOrder = displayOrder;
        this.isPreview = isPreview;
        setPublicationStatus(publicationStatus);
    }

    public boolean getIsPreview() {
        return isPreview;
    }

    public void setIsPreview(boolean isPreview) {
        this.isPreview = isPreview;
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
        if (!(object instanceof CourseContent)) {
            return false;
        }
        CourseContent other = (CourseContent) object;
        if ((this.id == null && other.id != null) || (this.id != null && !this.id.equals(other.id))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "com.ntt.language_center_management.entity.CourseContent[ id=" + id + " ]";
    }
    
}
