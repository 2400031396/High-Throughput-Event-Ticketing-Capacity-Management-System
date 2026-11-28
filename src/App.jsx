import { useEffect, useState } from 'react'
import api from './api/axiosConfig'
import './App.css'

function App() {
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(false)

  const [showAuth, setShowAuth] = useState(false)
  const [authMode, setAuthMode] = useState('login')

  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')

  const [loggedInUser, setLoggedInUser] = useState(
    localStorage.getItem('username')
  )

  const [bookingEvent, setBookingEvent] = useState(null)
  const [seats, setSeats] = useState(1)

  const [showCreateEvent, setShowCreateEvent] = useState(false)
  const [createEventLoading, setCreateEventLoading] = useState(false)

  const [eventName, setEventName] = useState('')
  const [eventVenue, setEventVenue] = useState('')
  const [eventDate, setEventDate] = useState('')
  const [totalSeats, setTotalSeats] = useState(100)
  const [ticketPrice, setTicketPrice] = useState(500)

  const [message, setMessage] = useState('')
  const [authLoading, setAuthLoading] = useState(false)
  const [bookingLoading, setBookingLoading] = useState(false)

  const [currentPage, setCurrentPage] = useState(
    window.location.hash === '#dashboard' ? 'dashboard' : 'home'
  )

  // Automatically clear notification after 5 seconds
  useEffect(() => {
    if (!message) return

    const timer = setTimeout(() => {
      setMessage('')
    }, 5000)

    return () => clearTimeout(timer)
  }, [message])

  // Fetch events after login
  useEffect(() => {
    if (loggedInUser) {
      fetchEvents()
    } else {
      setEvents([])
    }
  }, [loggedInUser])

  // Hash change listener for persisted page state
  useEffect(() => {
    const handleHashChange = () => {
      setCurrentPage(window.location.hash === '#dashboard' ? 'dashboard' : 'home')
    }

    window.addEventListener('hashchange', handleHashChange)
    return () => window.removeEventListener('hashchange', handleHashChange)
  }, [])

  // Fetch events
  const fetchEvents = async () => {
    setLoading(true)

    try {
      const response = await api.get('/api/events')
      setEvents(response.data)
      return response.data
    } catch (error) {
      console.error('Failed to fetch events:', error)
      return null
    } finally {
      setLoading(false)
    }
  }

  // Open Login
  const openLogin = () => {
    setAuthMode('login')
    setShowAuth(true)
    setMessage('')
  }

  // Open Register
  const openRegister = () => {
    setAuthMode('register')
    setShowAuth(true)
    setMessage('')
  }

  // Login and Register
  const handleAuth = async (e) => {
    e.preventDefault()
    setMessage('')
    setAuthLoading(true)

    try {
      if (authMode === 'register') {
        await api.post('/api/users/register', {
          username: username.trim(),
          password,
        })

        const registeredUsers = JSON.parse(
          localStorage.getItem('stagefront-registered-users') || '[]'
        )
        const registeredUsername = username.trim()
        if (!registeredUsers.includes(registeredUsername)) {
          registeredUsers.push(registeredUsername)
          localStorage.setItem(
            'stagefront-registered-users',
            JSON.stringify(registeredUsers)
          )
        }

        setMessage('Registration successful! Please login.')
        setAuthMode('login')
        setPassword('')
      } else {
        const response = await api.post('/api/users/login', {
          username: username.trim(),
          password,
        })

        if (!response.data.token) {
          setMessage('Login response did not contain a token.')
          return
        }

        localStorage.setItem('token', response.data.token)
        localStorage.setItem('username', response.data.username)
        localStorage.setItem(
          'stagefront-user',
          JSON.stringify({ username: response.data.username })
        )

        setLoggedInUser(response.data.username)
        setCurrentPage('dashboard')
        window.location.hash = 'dashboard'
        setShowAuth(false)
        setUsername('')
        setPassword('')

        setMessage('Login successful!')
      }
    } catch (error) {
      console.error('Authentication error:', error)

      setMessage(
        error.response?.data?.message ||
        error.response?.data?.error ||
        'Authentication failed. Please check your details.'
      )
    } finally {
      setAuthLoading(false)
    }
  }

  // Logout
  const handleLogout = () => {
    localStorage.removeItem('token')
    localStorage.removeItem('username')
    localStorage.removeItem('stagefront-user')

    setLoggedInUser(null)
    setCurrentPage('home')
    window.location.hash = 'home'

    setMessage('You have logged out.')
  }

  // Create Event
  const handleCreateEvent = async (e) => {
    e.preventDefault()

    const token = localStorage.getItem('token')

    if (!token) {
      setShowCreateEvent(false)
      openLogin()
      setMessage('Please login before adding an event.')
      return
    }

    const seatCount = Number(totalSeats)
    const price = Number(ticketPrice)

    if (!eventName.trim() || !eventVenue.trim() || !eventDate) {
      setMessage('Please fill in all event details.')
      return
    }

    if (!Number.isInteger(seatCount) || seatCount < 1) {
      setMessage('Total seats must be at least 1.')
      return
    }

    if (!Number.isFinite(price) || price < 0) {
      setMessage('Ticket price must be zero or greater.')
      return
    }

    setCreateEventLoading(true)
    setMessage('')

    try {
      const eventData = {
        name: eventName.trim(),
        venue: eventVenue.trim(),
        eventDate,
        totalSeats: seatCount,
        availableSeats: seatCount,
        price,
      }

      await api.post('/api/events', eventData, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      })

      setEventName('')
      setEventVenue('')
      setEventDate('')
      setTotalSeats(100)
      setTicketPrice(500)
      setShowCreateEvent(false)

      await fetchEvents()

      setMessage('Event created successfully!')
    } catch (error) {
      console.error('Create event error:', error)

      setMessage(
        error.response?.data?.message ||
        error.response?.data?.error ||
        'Unable to create event. Please try again.'
      )
    } finally {
      setCreateEventLoading(false)
    }
  }

  // Book Event
  const handleBooking = async (e) => {
    e.preventDefault()

    const token = localStorage.getItem('token')

    if (!token) {
      setBookingEvent(null)
      openLogin()
      setMessage('Please login before booking an event.')
      return
    }

    const bookedSeats = Number(seats)
    const eventId = bookingEvent.id

    if (!Number.isInteger(bookedSeats) || bookedSeats < 1) {
      setMessage('Please enter a valid number of seats.')
      return
    }

    setBookingLoading(true)
    setMessage('')

    try {
      const response = await api.post(
        `/api/events/${eventId}/reserve`,
        null,
        {
          params: { seats: bookedSeats },
          headers: {
            Authorization: `Bearer ${token}`,
          },
        }
      )

      console.log('Booking response:', response.data)

      setBookingEvent(null)
      setSeats(1)

      const updatedEvents = await fetchEvents()

      const updatedEvent = Array.isArray(updatedEvents)
        ? updatedEvents.find(
            (event) => String(event.id) === String(eventId)
          )
        : null

      const remainingSeats = updatedEvent
        ? updatedEvent.availableSeats
        : 'updated'

      setMessage(
        `Booking successful! You booked ${bookedSeats} seat(s). ${remainingSeats} seats remaining.`
      )

    } catch (error) {
      console.error('Booking error:', error)

      setMessage(
        error.response?.data?.message ||
        error.response?.data?.error ||
        'Booking failed. Please try again.'
      )
    } finally {
      setBookingLoading(false)
    }
  }

  // Delete Event
  const handleDeleteEvent = async (event) => {
    const token = localStorage.getItem('token')

    if (!token) {
      openLogin()
      setMessage('Please login before deleting an event.')
      return
    }

    if (!window.confirm(`Delete "${event.name}"?`)) return

    try {
      await api.delete(`/api/events/${event.id}`, {
        headers: { Authorization: `Bearer ${token}` },
      })

      await fetchEvents()
      setMessage('Event deleted successfully.')
    } catch (error) {
      console.error('Delete event error:', error)
      setMessage(
        error.response?.data?.message ||
        error.response?.data?.error ||
        'Unable to delete event.'
      )
    }
  }

  return (
    <>
      {/* SUCCESS / ERROR NOTIFICATION */}
      {message && (
        <div
          role="alert"
          style={{
            position: 'fixed',
            top: '20px',
            left: '50%',
            transform: 'translateX(-50%)',
            width: '90%',
            maxWidth: '650px',
            padding: '18px 22px',
            background: '#dcfce7',
            color: '#166534',
            border: '2px solid #22c55e',
            borderRadius: '10px',
            textAlign: 'center',
            fontWeight: 'bold',
            fontSize: '16px',
            zIndex: 99999,
            boxShadow: '0 5px 20px rgba(0,0,0,0.2)',
          }}
        >
          {message}
          <button
            type="button"
            onClick={() => setMessage('')}
            style={{
              marginLeft: '15px',
              border: 'none',
              background: 'transparent',
              color: '#166534',
              fontWeight: 'bold',
              cursor: 'pointer',
            }}
          >
            ✕
          </button>
        </div>
      )}

      {/* NAVBAR */}
      <nav className="navbar">
        <div className="logo">
          <span className="logo-icon">S</span>
          <span>StageFront</span>
        </div>

        <div className="nav-links">
          <a href="#home">Home</a>
          {loggedInUser && <a href="#events">Events</a>}
          <a href="#about">About</a>
        </div>

        {loggedInUser ? (
          <div>
            <span style={{ marginRight: '12px' }}>
              Hi, {loggedInUser}
            </span>
            <button
              type="button"
              className="login-btn"
              onClick={handleLogout}
            >
              Logout
            </button>
          </div>
        ) : (
          <div>
            <button
              type="button"
              className="login-btn"
              onClick={openLogin}
            >
              Login
            </button>
            <button
              type="button"
              className="login-btn"
              style={{ marginLeft: '10px' }}
              onClick={openRegister}
            >
              Register
            </button>
          </div>
        )}
      </nav>

      {/* DASHBOARD */}
      {loggedInUser && currentPage === 'dashboard' && (
        <section className="dashboard-hero" id="dashboard">
          <div>
            <span className="hero-tag">YOUR STAGEFRONT DASHBOARD</span>
            <h1>Welcome back, {loggedInUser}.</h1>
            <p>Browse live events, reserve seats, and manage your ticket experience.</p>
          </div>
        </section>
      )}

      {/* HERO */}
      {(!loggedInUser || currentPage !== 'dashboard') && (
      <section className="hero" id="home">
        <div className="hero-content">
          <span className="hero-tag">
            LIVE EVENTS. UNFORGETTABLE MOMENTS.
          </span>

          <h1>
            Your next
            <br />
            <span>great experience</span>
            <br />
            starts here.
          </h1>

          <p>
            Discover concerts, sports, and amazing live experiences.
            Book your tickets securely with StageFront.
          </p>

          {!loggedInUser ? (
            <button
              type="button"
              className="hero-btn"
              onClick={openRegister}
            >
              Get Started
            </button>
          ) : (
            <a href="#events" className="hero-btn">
              Explore Events
            </a>
          )}
        </div>
      </section>
      )}

      {/* EVENTS */}
      {loggedInUser && (
        <section className="events-section" id="events">
          <div className="section-heading">
            <div>
              <span className="section-tag">
                DISCOVER EXPERIENCES
              </span>
              <h2>Upcoming Events</h2>
            </div>

            <div>
              <p>Find your next unforgettable experience.</p>
              <button
                type="button"
                className="book-btn"
                style={{ marginTop: '12px' }}
                onClick={() => {
                  setShowCreateEvent(true)
                  setMessage('')
                }}
              >
                + Add Event
              </button>
            </div>
          </div>

          {loading ? (
            <p>Loading events...</p>
          ) : events.length === 0 ? (
            <p>No events available. Click Add Event to create one.</p>
          ) : (
            <div className="event-grid">
              {events.map((event) => (
                <div className="event-card" key={event.id}>
                  <div className="event-image">
                    <span className="event-icon">🎟️</span>
                    <span className="event-category">LIVE EVENT</span>
                  </div>

                  <div className="event-info">
                    <span className="event-date">
                      EVENT #{event.id}
                    </span>

                    <h3>{event.name || event.title || 'Event'}</h3>

                    <p>{event.venue || 'Venue not specified'}</p>

                    <p>
                      {event.description ||
                        'Experience an unforgettable event.'}
                    </p>

                    <div className="seat-summary">
                      <span><strong>{event.totalSeats ?? 0}</strong> Total</span>
                      <span><strong>{(event.totalSeats ?? 0) - (event.availableSeats ?? 0)}</strong> Booked</span>
                      <span><strong>{event.availableSeats ?? 0}</strong> Available</span>
                    </div>

                    <div className="event-bottom">
                      <strong>₹{event.price || 0}</strong>

                      <div style={{ display: 'flex', gap: '8px' }}>
                        <button
                          type="button"
                          className="book-btn"
                          onClick={() => {
                            setBookingEvent(event)
                            setSeats(1)
                            setMessage('')
                          }}
                        >
                          Book Now
                        </button>
                        <button
                          type="button"
                          className="delete-btn"
                          onClick={() => handleDeleteEvent(event)}
                        >
                          Delete
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      )}

      {/* ABOUT */}
      <section className="about-section" id="about">
        <h2>About StageFront</h2>
        <p>
          StageFront is an event ticketing platform powered by
          Spring Boot microservices, JWT authentication,
          and secure event booking.
        </p>
      </section>

      {/* FOOTER */}
      <footer>
        <p>© 2026 StageFront. All rights reserved.</p>
      </footer>

      {/* LOGIN / REGISTER MODAL */}
      {showAuth && (
        <div className="booking-overlay">
          <div className="booking-modal">
            <h2>
              {authMode === 'login' ? 'Login' : 'Create Account'}
            </h2>

            <p>
              {authMode === 'login'
                ? 'Login to view and book your favorite events.'
                : 'Register to get started with StageFront.'}
            </p>

            <form onSubmit={handleAuth}>
              <label>Username</label>
              <input
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="Enter username"
                required
              />

              <label>Password</label>
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter password"
                minLength={4}
                required
              />

              <div className="booking-actions">
                <button
                  type="button"
                  className="cancel-btn"
                  onClick={() => setShowAuth(false)}
                  disabled={authLoading}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="book-btn"
                  disabled={authLoading}
                >
                  {authLoading
                    ? 'Please wait...'
                    : authMode === 'login'
                    ? 'Login'
                    : 'Register'}
                </button>
              </div>
            </form>

            <p style={{ marginTop: '20px', textAlign: 'center' }}>
              {authMode === 'login'
                ? "Don't have an account?"
                : 'Already have an account?'}
            </p>

            <button
              type="button"
              className="book-btn"
              style={{ width: '100%', marginTop: '10px' }}
              onClick={() => {
                setAuthMode(
                  authMode === 'login' ? 'register' : 'login'
                )
                setMessage('')
              }}
            >
              {authMode === 'login'
                ? 'Create Account'
                : 'Login Instead'}
            </button>
          </div>
        </div>
      )}

      {/* ADD EVENT MODAL */}
      {showCreateEvent && (
        <div className="booking-overlay">
          <div className="booking-modal">
            <h2>Add New Event</h2>
            <p>Enter the details below to create an event.</p>

            <form onSubmit={handleCreateEvent}>
              <label>Event Name</label>
              <input
                type="text"
                value={eventName}
                onChange={(e) => setEventName(e.target.value)}
                placeholder="Example: Music Concert"
                required
              />

              <label>Venue</label>
              <input
                type="text"
                value={eventVenue}
                onChange={(e) => setEventVenue(e.target.value)}
                placeholder="Example: Vijayawada Stadium"
                required
              />

              <label>Event Date and Time</label>
              <input
                type="datetime-local"
                value={eventDate}
                onChange={(e) => setEventDate(e.target.value)}
                required
              />

              <label>Total Seats</label>
              <input
                type="number"
                min="1"
                value={totalSeats}
                onChange={(e) => setTotalSeats(e.target.value)}
                required
              />

              <label>Ticket Price (₹)</label>
              <input
                type="number"
                min="0"
                step="0.01"
                value={ticketPrice}
                onChange={(e) => setTicketPrice(e.target.value)}
                placeholder="Example: 500"
                required
              />

              <div className="booking-actions">
                <button
                  type="button"
                  className="cancel-btn"
                  onClick={() => setShowCreateEvent(false)}
                  disabled={createEventLoading}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="book-btn"
                  disabled={createEventLoading}
                >
                  {createEventLoading ? 'Creating...' : 'Save Event'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* BOOKING MODAL */}
      {bookingEvent && (
        <div className="booking-overlay">
          <div className="booking-modal">
            <h2>Book Event</h2>

            <p>
              Event: {bookingEvent.name || bookingEvent.title}
            </p>

            <p>Price: ₹{bookingEvent.price || 0}</p>

            <form onSubmit={handleBooking}>
              <label>Number of seats</label>
              <input
                type="number"
                min="1"
                max="10"
                value={seats}
                onChange={(e) => setSeats(e.target.value)}
                required
              />

              <div className="booking-actions">
                <button
                  type="button"
                  className="cancel-btn"
                  onClick={() => setBookingEvent(null)}
                  disabled={bookingLoading}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="book-btn"
                  disabled={bookingLoading}
                >
                  {bookingLoading ? 'Booking...' : 'Confirm Booking'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  )
}

export default App
