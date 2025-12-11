# QuickRide Rider Portal

React.js application for the QuickRide rider portal with real-time ride tracking and dynamic pricing.

## Features

- User authentication (login/register)
- Real-time ride request with Mapbox integration
- Live ride tracking with WebSocket updates
- Fare estimation before booking
- Ride history with pagination
- User profile management

## Prerequisites

- Node.js 16+ and npm
- Mapbox API token

## Setup

1. Install dependencies:
```bash
npm install
```

2. Configure environment variables:
```bash
cp .env.example .env
```

Edit `.env` and add your Mapbox token:
```
REACT_APP_MAPBOX_TOKEN=your_mapbox_token_here
```

3. Start the development server:
```bash
npm start
```

The app will open at http://localhost:3000

## Available Scripts

- `npm start` - Run development server
- `npm build` - Build for production
- `npm test` - Run tests

## Project Structure

```
src/
├── components/       # Reusable components
│   ├── Navigation.tsx
│   ├── ProtectedRoute.tsx
│   ├── RideRequest.tsx
│   └── RideTracking.tsx
├── pages/           # Page components
│   ├── Dashboard.tsx
│   ├── Login.tsx
│   ├── Register.tsx
│   ├── RideHistory.tsx
│   └── Profile.tsx
├── services/        # API services
│   ├── api.ts
│   ├── authService.ts
│   ├── rideService.ts
│   ├── userService.ts
│   └── websocketService.ts
├── store/           # Redux store
│   ├── slices/
│   │   ├── authSlice.ts
│   │   └── rideSlice.ts
│   └── index.ts
├── App.tsx
└── index.tsx
```

## Technologies

- React 18 with TypeScript
- Redux Toolkit for state management
- React Router for navigation
- Axios for API calls
- Mapbox GL JS for maps
- WebSocket for real-time updates
