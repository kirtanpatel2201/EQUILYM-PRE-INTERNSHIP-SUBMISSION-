package com.caretrack.jpa;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Topic: Hibernate Relationships
 * Sub-topics: @OneToOne, @OneToMany / @ManyToOne, @ManyToMany with @JoinTable,
 *             owning vs inverse side (mappedBy), LAZY fetching, cascade, orphanRemoval,
 *             bidirectional sync helpers, proxy-safe equals/hashCode
 * Reference: https://docs.jboss.org/hibernate/orm/6.4/userguide/html_single/Hibernate_User_Guide.html#associations
 */
public class HibernateRelationships {

    // 1. AGGREGATE ROOT: PatientEntity
    @Entity
    @Table(name = "patients")
    public static class PatientEntity {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false, unique = true, length = 32)
        private String mrn;

        @Column(nullable = false, length = 100)
        private String fullName;

        // Inverse side of 1:1 — foreign key lives on medical_profiles.patient_id
        @OneToOne(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
        private MedicalProfileEntity medicalProfile;

        // Inverse side of 1:N — always prefer Set or keep both sides synchronized
        @OneToMany(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true)
        private Set<AppointmentEntity> appointments = new HashSet<>();

        protected PatientEntity() {
        }

        public PatientEntity(String mrn, String fullName) {
            this.mrn = mrn;
            this.fullName = fullName;
        }

        // Bidirectional helper for 1:1 (clears previous links when replacing or detaching)
        public void attachMedicalProfile(MedicalProfileEntity profile) {
            if (this.medicalProfile == profile) {
                return;
            }
            if (this.medicalProfile != null) {
                this.medicalProfile.setPatient(null);
            }
            if (profile != null && profile.getPatient() != null && profile.getPatient() != this) {
                profile.getPatient().medicalProfile = null;
            }
            this.medicalProfile = profile;
            if (profile != null) {
                profile.setPatient(this);
            }
        }

        // Bidirectional helpers for 1:N
        public void addAppointment(AppointmentEntity appointment) {
            if (appointment == null) {
                return;
            }
            if (appointment.getPatient() != null && appointment.getPatient() != this) {
                appointment.getPatient().appointments.remove(appointment);
            }
            appointments.add(appointment);
            appointment.setPatient(this);
        }

        public void removeAppointment(AppointmentEntity appointment) {
            if (appointment != null && appointments.remove(appointment)) {
                appointment.setPatient(null);
            }
        }

        public Long getId() {
            return id;
        }

        public String getMrn() {
            return mrn;
        }

        public String getFullName() {
            return fullName;
        }

        public MedicalProfileEntity getMedicalProfile() {
            return medicalProfile;
        }

        public Set<AppointmentEntity> getAppointments() {
            return Collections.unmodifiableSet(appointments);
        }

        // Natural business key equality is safe across transient, managed, and proxy states
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PatientEntity other)) return false;
            return mrn != null && Objects.equals(mrn, other.getMrn());
        }

        @Override
        public int hashCode() {
            return PatientEntity.class.hashCode();
        }
    }

    // 2. ONE-TO-ONE OWNING SIDE: MedicalProfileEntity
    @Entity
    @Table(name = "medical_profiles")
    public static class MedicalProfileEntity {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(length = 10)
        private String bloodGroup;

        @Column(length = 500)
        private String allergies;

        // Owning side holds the unique FK column patient_id
        @OneToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "patient_id", nullable = false, unique = true)
        private PatientEntity patient;

        protected MedicalProfileEntity() {
        }

        public MedicalProfileEntity(String bloodGroup, String allergies) {
            this.bloodGroup = bloodGroup;
            this.allergies = allergies;
        }

        public Long getId() {
            return id;
        }

        public String getBloodGroup() {
            return bloodGroup;
        }

        public String getAllergies() {
            return allergies;
        }

        public PatientEntity getPatient() {
            return patient;
        }

        void setPatient(PatientEntity patient) {
            this.patient = patient;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof MedicalProfileEntity other)) return false;
            return id != null && id.equals(other.getId());
        }

        @Override
        public int hashCode() {
            return MedicalProfileEntity.class.hashCode();
        }
    }

    // 3. MANY-TO-ONE (owning side of 1:N) + MANY-TO-MANY (owning side)
    @Entity
    @Table(name = "appointments")
    public static class AppointmentEntity {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false)
        private LocalDateTime scheduledAt;

        @Column(nullable = false, length = 80)
        private String department;

        // Always set LAZY explicitly on @ManyToOne (default in JPA is EAGER!)
        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "patient_id", nullable = false)
        private PatientEntity patient;

        // Never use CascadeType.ALL/REMOVE on @ManyToMany to avoid deleting shared reference tags
        @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
        @JoinTable(
                name = "appointment_tags",
                joinColumns = @JoinColumn(name = "appointment_id"),
                inverseJoinColumns = @JoinColumn(name = "tag_id"))
        private Set<TreatmentTagEntity> tags = new HashSet<>();

        protected AppointmentEntity() {
        }

        public AppointmentEntity(LocalDateTime scheduledAt, String department) {
            this.scheduledAt = scheduledAt;
            this.department = department;
        }

        public void addTag(TreatmentTagEntity tag) {
            tags.add(tag);
            tag.getAppointmentsInternal().add(this);
        }

        public void removeTag(TreatmentTagEntity tag) {
            if (tag != null && tags.remove(tag)) {
                tag.getAppointmentsInternal().remove(this);
            }
        }

        public Long getId() {
            return id;
        }

        public LocalDateTime getScheduledAt() {
            return scheduledAt;
        }

        public String getDepartment() {
            return department;
        }

        public PatientEntity getPatient() {
            return patient;
        }

        void setPatient(PatientEntity patient) {
            this.patient = patient;
        }

        public Set<TreatmentTagEntity> getTags() {
            return Collections.unmodifiableSet(tags);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof AppointmentEntity other)) return false;
            return id != null && id.equals(other.getId());
        }

        @Override
        public int hashCode() {
            return AppointmentEntity.class.hashCode();
        }
    }

    // 4. MANY-TO-MANY INVERSE SIDE: TreatmentTagEntity
    @Entity
    @Table(name = "treatment_tags")
    public static class TreatmentTagEntity {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false, unique = true, length = 40)
        private String code;

        @Column(nullable = false, length = 100)
        private String label;

        @ManyToMany(mappedBy = "tags")
        private Set<AppointmentEntity> appointments = new HashSet<>();

        protected TreatmentTagEntity() {
        }

        public TreatmentTagEntity(String code, String label) {
            this.code = code;
            this.label = label;
        }

        public Long getId() {
            return id;
        }

        public String getCode() {
            return code;
        }

        public String getLabel() {
            return label;
        }

        public Set<AppointmentEntity> getAppointments() {
            return Collections.unmodifiableSet(appointments);
        }

        Set<AppointmentEntity> getAppointmentsInternal() {
            return appointments;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof TreatmentTagEntity other)) return false;
            return code != null && Objects.equals(code, other.getCode());
        }

        @Override
        public int hashCode() {
            return TreatmentTagEntity.class.hashCode();
        }
    }
}
