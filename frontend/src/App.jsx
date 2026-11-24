
import { useEffect, useState } from "react";

function App() {

  const [message, setMessage] = useState("Connecting...");

  useEffect(() => {
    fetch("http://localhost:8080/api/hello")
      .then(response => {
        if (!response.ok) {
          throw new Error("Request failed");
        }
        return response.json();
      })
      .then(data => setMessage(data.message))
      .catch(() => setMessage("Backend connection failed"));
  }, []);

  return (
    <div style={{
      textAlign: "center",
      marginTop: "100px"
    }}>
      <h1>FoodLoop</h1>

      <p>Save Food. Save Money. Save the Planet.</p>

      <h2>{message}</h2>
    </div>
  );
}

export default App;
