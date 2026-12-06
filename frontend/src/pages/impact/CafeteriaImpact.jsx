import StudentImpact from "./StudentImpact.jsx";

export default function CafeteriaImpact({
    token,
    role = "CAFETERIA"
}) {

    return (
        <StudentImpact
            token={token}
            role={role}
            showWaste
        />
    );
}