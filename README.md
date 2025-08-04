# Code Collab

[![Example of collaboration and downloading a file uploaded from S3](https://i.gyazo.com/b2b3257b7fb60b74eb4265128fb5aea6.gif)](https://gyazo.com/b2b3257b7fb60b74eb4265128fb5aea6)

## Overview

Code Collab is a website that allows users to edit and execute code in 5+ languages locally or collaboratively in passcode protected rooms. By using websockets for real-time messaging, users can see instantaneous code editor updates.

## Technical Architecture 

* **Frontend:** Next.js with TypeScript and TailwindCSS for styling
* **WebSockets:** SockJS and STOMP.js for real-time code collaboration 
* **Backend:** Spring Boot to serve all RESTful API endpoints
* **Database & Authentication:** Containerized PostgreSQL database and custom JWT Authentication
* **Amazon S3:** Used to serve user uploaded files to and from the cloud
